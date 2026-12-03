package com.fleetsphere.fuel;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.fuel.dto.FuelAlertResponse;
import com.fleetsphere.fuel.dto.FuelEfficiencyResponse;
import com.fleetsphere.fuel.dto.FuelRequest;
import com.fleetsphere.fuel.dto.FuelResponse;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.roles.Roles;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import com.fleetsphere.vehicles.VehicleService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FuelService {

    private final FuelRecordRepository repository;
    private final FuelAlertRepository alertRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;
    private final TripRepository tripRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher events;
    private final double abnormalThreshold;

    public FuelService(FuelRecordRepository repository, FuelAlertRepository alertRepository,
                       VehicleRepository vehicleRepository, VehicleService vehicleService,
                       TripRepository tripRepository, NotificationService notificationService,
                       ApplicationEventPublisher events,
                       @Value("${fleet.notifications.abnormal-fuel-threshold:14.0}") double abnormalThreshold) {
        this.repository = repository;
        this.alertRepository = alertRepository;
        this.vehicleRepository = vehicleRepository;
        this.vehicleService = vehicleService;
        this.tripRepository = tripRepository;
        this.notificationService = notificationService;
        this.events = events;
        this.abnormalThreshold = abnormalThreshold;
    }

    @Transactional(readOnly = true)
    public PagedResponse<FuelResponse> list(Pageable pageable, UUID vehicleId, Instant from, Instant to) {
        Specification<FuelRecord> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vehicleId != null) predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("purchaseDate"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("purchaseDate"), to));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(FuelService::toResponse));
    }

    @Audited(action = "FUEL_RECORDED", entityType = "FUEL_RECORD")
    public FuelResponse record(FuelRequest request) {
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        FuelRecord record = new FuelRecord();
        record.vehicle = vehicle;
        if (request.tripId() != null) {
            Trip trip = tripRepository.findById(request.tripId())
                    .orElseThrow(() -> new ResourceNotFoundException("Trip not found: " + request.tripId()));
            record.trip = trip;
        }
        record.purchaseDate = request.purchaseDate() == null ? Instant.now() : request.purchaseDate();
        record.liters = request.liters();
        record.pricePerLiter = request.pricePerLiter();
        record.amount = request.amount() == null
                ? Math.round(request.liters() * request.pricePerLiter() * 100D) / 100D : request.amount();
        record.odometerKm = request.odometerKm();
        record.station = request.station();
        record.paymentReference = request.paymentReference();
        record.notes = request.notes();
        FuelRecord saved = repository.save(record);
        if (record.odometerKm != null) {
            vehicleService.updateOdometer(vehicle.getId(), record.odometerKm);
        }
        detectAbnormalConsumption(saved);
        notificationService.createForRoles(Roles.FINANCE, "FUEL_PURCHASE", "Fuel purchase recorded",
                vehicle.registrationNumber + " - " + saved.liters + "L", Notification.Severity.INFO, saved.getId());
        events.publishEvent(new FuelPurchasedEvent(saved.getId(), vehicle.getId(),
                record.trip == null ? null : record.trip.getId(), BigDecimal.valueOf(saved.amount),
                saved.purchaseDate, saved.paymentReference));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FuelEfficiencyResponse> efficiency(UUID vehicleId) {
        List<Vehicle> vehicles = vehicleId == null ? vehicleRepository.findAll()
                : List.of(vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + vehicleId)));
        return vehicles.stream().map(vehicle -> {
            List<FuelRecord> records = repository.findByVehicleIdOrderByPurchaseDateAsc(vehicle.getId());
            double totalLiters = records.stream().mapToDouble(r -> r.liters == null ? 0 : r.liters).sum();
            double totalAmount = records.stream().mapToDouble(r -> r.amount == null ? 0 : r.amount).sum();
            double minOdometer = records.stream().filter(r -> r.odometerKm != null)
                    .mapToDouble(r -> r.odometerKm).min().orElse(0D);
            double maxOdometer = records.stream().filter(r -> r.odometerKm != null)
                    .mapToDouble(r -> r.odometerKm).max().orElse(0D);
            double distance = Math.max(0D, maxOdometer - minOdometer);
            double kmPerLiter = totalLiters == 0 ? 0 : distance / totalLiters;
            double litersPer100Km = distance == 0 ? 0 : totalLiters / distance * 100D;
            double avgPrice = totalLiters == 0 ? 0 : totalAmount / totalLiters;
            return new FuelEfficiencyResponse(vehicle.getId(), vehicle.registrationNumber, records.size(),
                    round(totalLiters), round(totalAmount), round(distance), round(kmPerLiter),
                    round(litersPer100Km), round(avgPrice));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<FuelAlertResponse> alerts() {
        return alertRepository.findTop100ByOrderByOccurredAtDesc().stream()
                .map(FuelService::toAlertResponse).toList();
    }

    public void acknowledgeAlert(UUID alertId) {
        FuelAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Fuel alert not found: " + alertId));
        alert.acknowledged = true;
        alertRepository.save(alert);
    }

    private void detectAbnormalConsumption(FuelRecord record) {
        if (record.odometerKm == null || record.liters == null) return;
        List<FuelRecord> previous = repository.findByVehicleIdOrderByPurchaseDateAsc(record.vehicle.getId())
                .stream().filter(r -> !r.getId().equals(record.getId()) && r.odometerKm != null && r.liters != null)
                .sorted(java.util.Comparator.comparing(r -> r.odometerKm)).toList();
        if (previous.isEmpty()) return;
        FuelRecord prior = previous.get(previous.size() - 1);
        double distance = record.odometerKm - prior.odometerKm;
        if (distance <= 0) return;
        double observed = record.liters / distance * 100D;
        double baseline = abnormalThreshold;
        if (previous.size() >= 2) {
            FuelRecord beforePrior = previous.get(previous.size() - 2);
            double priorDistance = prior.odometerKm - beforePrior.odometerKm;
            if (priorDistance > 0) baseline = prior.liters / priorDistance * 100D;
        }
        double limit = Math.max(abnormalThreshold, baseline * 1.25);
        if (observed > limit) {
            FuelAlert alert = new FuelAlert();
            alert.vehicle = record.vehicle;
            alert.fuelRecord = record;
            alert.type = "ABNORMAL_CONSUMPTION";
            alert.message = String.format("Observed %.2f L/100km exceeds threshold %.2f L/100km", observed, limit);
            alert.observedValue = round(observed);
            alert.thresholdValue = round(limit);
            alert.occurredAt = Instant.now();
            alertRepository.save(alert);
            notificationService.createForRoles(Roles.MAINTENANCE, "FUEL_ALERT", "Abnormal fuel consumption",
                    record.vehicle.registrationNumber + ": " + alert.message,
                    Notification.Severity.WARNING, alert.getId());
        }
    }

    private static double round(double value) {
        return Math.round(value * 100D) / 100D;
    }

    public static FuelResponse toResponse(FuelRecord record) {
        return new FuelResponse(record.getId(), record.vehicle.getId(), record.vehicle.registrationNumber,
                record.trip == null ? null : record.trip.getId(), record.purchaseDate, record.liters,
                record.pricePerLiter, record.amount, record.odometerKm, record.station,
                record.paymentReference, record.getCreatedAt());
    }

    private static FuelAlertResponse toAlertResponse(FuelAlert alert) {
        return new FuelAlertResponse(alert.getId(), alert.vehicle.getId(), alert.vehicle.registrationNumber,
                alert.type, alert.message, alert.observedValue, alert.thresholdValue, alert.acknowledged,
                alert.occurredAt);
    }
}
