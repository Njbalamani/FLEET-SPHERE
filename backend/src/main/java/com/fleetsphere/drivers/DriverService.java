package com.fleetsphere.drivers;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.drivers.dto.DriverActivityResponse;
import com.fleetsphere.drivers.dto.DriverRequest;
import com.fleetsphere.drivers.dto.DriverResponse;
import com.fleetsphere.drivers.dto.DriverStatusRequest;
import com.fleetsphere.drivers.dto.DriverVerificationRequest;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.trips.TripStatus;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.vehicles.VehicleService;
import com.fleetsphere.vehicles.dto.VehicleAssignRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class DriverService {

    public static final List<TripStatus> ACTIVE_STATUSES = List.of(
            TripStatus.APPROVED, TripStatus.ASSIGNED, TripStatus.IN_PROGRESS);

    private final DriverRepository repository;
    private final DriverActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;
    private final VehicleService vehicleService;
    private final NotificationService notificationService;

    public DriverService(DriverRepository repository, DriverActivityRepository activityRepository,
                         UserRepository userRepository, TripRepository tripRepository,
                         VehicleService vehicleService, NotificationService notificationService) {
        this.repository = repository;
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.tripRepository = tripRepository;
        this.vehicleService = vehicleService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<DriverResponse> list(Pageable pageable, DriverStatus status,
                                              VerificationStatus verification, Boolean available, String search) {
        Specification<Driver> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (verification != null) predicates.add(cb.equal(root.get("verificationStatus"), verification));
            if (available != null) predicates.add(cb.equal(root.get("available"), available));
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("licenseNumber")), value),
                        cb.like(cb.lower(root.get("user").get("fullName")), value),
                        cb.like(cb.lower(root.get("user").get("email")), value)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(DriverService::toResponse));
    }

    @Transactional(readOnly = true)
    public DriverResponse get(UUID id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Driver findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + id));
    }

    @Audited(action = "DRIVER_REGISTERED", entityType = "DRIVER")
    public DriverResponse register(DriverRequest request) {
        if (repository.existsByUserId(request.userId())) {
            throw new BusinessException("A driver profile already exists for this user", HttpStatus.CONFLICT);
        }
        if (repository.existsByLicenseNumberIgnoreCase(request.licenseNumber())) {
            throw new BusinessException("Licence number already registered", HttpStatus.CONFLICT);
        }
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.userId()));
        if (user.role != Role.DRIVER) {
            throw new BusinessException("Selected user does not have the DRIVER role");
        }
        Driver driver = new Driver();
        apply(driver, request, user);
        Driver saved = repository.save(driver);
        activity(saved, "REGISTERED", "Driver profile registered");
        return toResponse(saved);
    }

    @Audited(action = "DRIVER_VERIFIED", entityType = "DRIVER")
    public DriverResponse verify(UUID id, DriverVerificationRequest request) {
        Driver driver = findEntity(id);
        driver.verificationStatus = request.verificationStatus();
        driver.verifiedAt = Instant.now();
        if (request.verificationStatus() == VerificationStatus.REJECTED) {
            driver.available = false;
        }
        Driver saved = repository.save(driver);
        activity(saved, "VERIFICATION_" + request.verificationStatus().name(),
                request.notes() == null ? "Verification updated" : request.notes());
        notificationService.createForUser(driver.user.getId(), "DRIVER_VERIFICATION",
                "Driver verification updated", "Your verification status is now " + request.verificationStatus(),
                NotificationServiceSeverity(request.verificationStatus()), saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "DRIVER_STATUS_CHANGED", entityType = "DRIVER")
    public DriverResponse changeStatus(UUID id, DriverStatusRequest request) {
        Driver driver = findEntity(id);
        driver.status = request.status();
        if (request.status() != DriverStatus.ACTIVE) {
            driver.available = false;
        }
        Driver saved = repository.save(driver);
        activity(saved, "STATUS_" + request.status().name(), "Driver status changed");
        return toResponse(saved);
    }

    public void setAvailable(UUID id, boolean available) {
        Driver driver = findEntity(id);
        driver.available = available;
        repository.save(driver);
    }

    public Object assignVehicle(UUID driverId, UUID vehicleId, Instant startAt) {
        Driver driver = findEntity(driverId);
        checkAvailable(driverId, startAt == null ? Instant.now() : startAt,
                startAt == null ? Instant.now().plusSeconds(3600) : startAt.plusSeconds(3600));
        return vehicleService.assign(vehicleId, new VehicleAssignRequest(driverId, startAt, "Assigned from driver module"));
    }

    public void checkAvailable(UUID driverId, Instant start, Instant end) {
        Driver driver = findEntity(driverId);
        if (driver.status != DriverStatus.ACTIVE) throw new BusinessException("Driver is not active");
        if (!driver.available) throw new BusinessException("Driver is not available");
        if (driver.verificationStatus != VerificationStatus.VERIFIED) throw new BusinessException("Driver is not verified");
        if (driver.licenseExpiry.isBefore(LocalDate.now())) throw new BusinessException("Driver licence has expired");
        if (tripRepository.existsDriverConflict(driverId, start, end, ACTIVE_STATUSES)) {
            throw new BusinessException("Driver has a conflicting trip in the requested period", HttpStatus.CONFLICT);
        }
    }

    public void recordCompletion(UUID driverId, boolean onTime) {
        Driver driver = findEntity(driverId);
        driver.totalTrips = (driver.totalTrips == null ? 0 : driver.totalTrips) + 1;
        if (onTime) {
            driver.onTimeDeliveries = (driver.onTimeDeliveries == null ? 0 : driver.onTimeDeliveries) + 1;
        }
        int total = driver.totalTrips;
        int onTimeCount = driver.onTimeDeliveries;
        driver.performanceScore = total == 0 ? 100D : Math.round((onTimeCount * 100D / total) * 10D) / 10D;
        driver.available = true;
        repository.save(driver);
        activity(driver, "TRIP_COMPLETED", onTime ? "Trip completed on time" : "Trip completed late");
    }

    @Transactional(readOnly = true)
    public List<DriverActivityResponse> activities(UUID driverId) {
        return activityRepository.findByDriverIdOrderByOccurredAtDesc(driverId).stream()
                .map(a -> new DriverActivityResponse(a.getId(), a.driver.getId(), a.type, a.description, a.occurredAt))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DriverTripHistoryResponse> history(UUID driverId) {
        return tripRepository.findByDriverIdOrderByScheduledDepartureDesc(driverId).stream()
                .map(t -> new DriverTripHistoryResponse(t.getId(), t.tripNumber, t.title, t.pickupLocation,
                        t.destinationLocation, t.scheduledDeparture, t.status))
                .toList();
    }

    public void activity(Driver driver, String type, String description) {
        DriverActivity activity = new DriverActivity();
        activity.driver = driver;
        activity.type = type;
        activity.description = description;
        activity.occurredAt = Instant.now();
        activityRepository.save(activity);
    }

    private Notification.Severity NotificationServiceSeverity(VerificationStatus status) {
        return status == VerificationStatus.REJECTED ? Notification.Severity.WARNING : Notification.Severity.INFO;
    }

    private void apply(Driver driver, DriverRequest request, User user) {
        driver.user = user;
        driver.licenseNumber = request.licenseNumber().trim().toUpperCase();
        driver.licenseIssuer = request.licenseIssuer();
        driver.licenseExpiry = request.licenseExpiry();
        driver.hireDate = request.hireDate();
        driver.notes = request.notes();
    }

    public static DriverResponse toResponse(Driver driver) {
        return new DriverResponse(driver.getId(), driver.user.getId(), driver.user.fullName, driver.user.email,
                driver.licenseNumber, driver.licenseIssuer, driver.licenseExpiry, driver.verificationStatus,
                driver.status, driver.available, driver.performanceScore, driver.totalTrips,
                driver.onTimeDeliveries, driver.hireDate, driver.getCreatedAt());
    }

    public record DriverTripHistoryResponse(UUID id, String tripNumber, String title, String pickupLocation,
                                            String destinationLocation, Instant scheduledDeparture,
                                            TripStatus status) {
    }
}
