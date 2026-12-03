package com.fleetsphere.compliance;

import com.fleetsphere.drivers.Driver;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.users.Role;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ComplianceService {

    private static final List<Role> ALERT_ROLES = List.of(Role.SUPER_ADMIN, Role.FLEET_MANAGER,
            Role.OPERATIONS_MANAGER, Role.MAINTENANCE_ENGINEER, Role.FINANCE_OFFICER);

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;

    public ComplianceService(VehicleRepository vehicleRepository, DriverRepository driverRepository,
                             NotificationService notificationService) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.notificationService = notificationService;
    }

    public List<ComplianceItem> expiring(int days, int limit) {
        int window = Math.max(1, Math.min(days, 3650));
        int max = Math.max(1, Math.min(limit, 500));
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<ComplianceItem> items = new ArrayList<>();

        for (Vehicle vehicle : vehicleRepository.findAll()) {
            addVehicle(items, vehicle, vehicle.registrationExpiry, "VEHICLE_REGISTRATION",
                    "Registration expiry", today, window);
            addVehicle(items, vehicle, vehicle.insuranceExpiry, "VEHICLE_INSURANCE",
                    "Insurance expiry", today, window);
        }
        for (Driver driver : driverRepository.findAll()) {
            if (driver.licenseExpiry == null) {
                continue;
            }
            long remaining = ChronoUnit.DAYS.between(today, driver.licenseExpiry);
            if (remaining <= window) {
                String name = driver.user == null ? driver.licenseNumber : driver.user.fullName;
                items.add(new ComplianceItem("DRIVER_LICENSE", driver.getId(), driver.licenseNumber, name,
                        driver.licenseExpiry.atStartOfDay(ZoneOffset.UTC).toInstant(), remaining,
                        severity(remaining)));
            }
        }

        return items.stream()
                .sorted(Comparator.comparing(ComplianceItem::expiryDate))
                .limit(max)
                .toList();
    }

    private void addVehicle(List<ComplianceItem> items, Vehicle vehicle, Instant expiry, String type,
                            String label, LocalDate today, int window) {
        if (expiry == null) {
            return;
        }
        LocalDate expiryDate = expiry.atZone(ZoneOffset.UTC).toLocalDate();
        long remaining = ChronoUnit.DAYS.between(today, expiryDate);
        if (remaining <= window) {
            items.add(new ComplianceItem(type, vehicle.getId(), vehicle.registrationNumber,
                    vehicle.make + " " + vehicle.model + " - " + label, expiry, remaining,
                    severity(remaining)));
        }
    }

    private String severity(long remaining) {
        if (remaining <= 7) {
            return "CRITICAL";
        }
        if (remaining <= 30) {
            return "WARNING";
        }
        return "INFO";
    }

    @Scheduled(cron = "0 0 8 * * MON")
    @Transactional
    public void notifyExpiringItems() {
        for (ComplianceItem item : expiring(30, 200)) {
            notificationService.createForRoles(ALERT_ROLES, "COMPLIANCE_EXPIRY", item.subject(),
                    item.type().replace('_', ' ') + " on " + item.expiryDate() + " ("
                            + item.daysRemaining() + " days remaining)",
                    item.severity().equals("CRITICAL") ? Notification.Severity.CRITICAL
                            : Notification.Severity.WARNING,
                    item.entityId());
        }
    }

    public record ComplianceItem(String type, UUID entityId, String reference, String subject,
                                 Instant expiryDate, long daysRemaining, String severity) {
    }
}
