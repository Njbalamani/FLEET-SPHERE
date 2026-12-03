package com.fleetsphere.trips;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.drivers.Driver;
import com.fleetsphere.drivers.DriverService;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.routes.Route;
import com.fleetsphere.routes.RouteRepository;
import com.fleetsphere.trips.dto.TripAssignRequest;
import com.fleetsphere.trips.dto.TripCancelRequest;
import com.fleetsphere.trips.dto.TripCompleteRequest;
import com.fleetsphere.trips.dto.TripRequest;
import com.fleetsphere.trips.dto.TripResponse;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import com.fleetsphere.vehicles.VehicleService;
import com.fleetsphere.vehicles.VehicleStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TripService {

    private final TripRepository repository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;
    private final DriverService driverService;
    private final RouteRepository routeRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher events;

    public TripService(TripRepository repository, UserRepository userRepository, VehicleRepository vehicleRepository,
                       VehicleService vehicleService, DriverService driverService, RouteRepository routeRepository,
                       NotificationService notificationService, ApplicationEventPublisher events) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.vehicleService = vehicleService;
        this.driverService = driverService;
        this.routeRepository = routeRepository;
        this.notificationService = notificationService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PagedResponse<TripResponse> list(Pageable pageable, TripStatus status, UUID driverId, UUID vehicleId,
                                            Instant from, Instant to) {
        Specification<Trip> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (driverId != null) predicates.add(cb.equal(root.get("driver").get("id"), driverId));
            if (vehicleId != null) predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("scheduledDeparture"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("scheduledDeparture"), to));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(TripService::toResponse));
    }

    @Transactional(readOnly = true)
    public TripResponse get(UUID id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Trip findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found: " + id));
    }

    @Audited(action = "TRIP_CREATED", entityType = "TRIP")
    public TripResponse create(TripRequest request) {
        validateSchedule(request.scheduledDeparture(), request.scheduledArrival());
        User requester = currentUser();
        Trip trip = new Trip();
        trip.tripNumber = generateTripNumber();
        trip.title = request.title();
        trip.requestedBy = requester;
        trip.pickupLocation = request.pickupLocation();
        trip.destinationLocation = request.destinationLocation();
        trip.scheduledDeparture = request.scheduledDeparture();
        trip.scheduledArrival = request.scheduledArrival();
        trip.cargoDescription = request.cargoDescription();
        trip.status = TripStatus.REQUESTED;
        if (request.routeId() != null) {
            Route route = routeRepository.findById(request.routeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + request.routeId()));
            trip.distanceKm = route.distanceKm;
        } else {
            trip.distanceKm = request.distanceKm();
        }
        Trip saved = repository.save(trip);
        notificationService.createForRoles(List.of(Role.FLEET_MANAGER, Role.OPERATIONS_MANAGER),
                "TRIP_REQUESTED", "New trip request", saved.tripNumber + ": " + saved.title,
                Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "TRIP_APPROVED", entityType = "TRIP")
    public TripResponse approve(UUID tripId) {
        Trip trip = findEntity(tripId);
        if (trip.status != TripStatus.REQUESTED) {
            throw new BusinessException("Only requested trips can be approved");
        }
        trip.status = TripStatus.APPROVED;
        return toResponse(repository.save(trip));
    }

    @Audited(action = "TRIP_ASSIGNED", entityType = "TRIP")
    public TripResponse assign(UUID tripId, TripAssignRequest request) {
        Trip trip = findEntity(tripId);
        if (trip.status != TripStatus.APPROVED) {
            throw new BusinessException("Only approved trips can be assigned");
        }
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        if (vehicle.status != VehicleStatus.AVAILABLE) {
            throw new BusinessException("Vehicle is not available: " + vehicle.status);
        }
        if (repository.existsVehicleConflict(vehicle.getId(), trip.scheduledDeparture, trip.scheduledArrival,
                DriverService.ACTIVE_STATUSES)) {
            throw new BusinessException("Vehicle is already assigned to a conflicting trip", HttpStatus.CONFLICT);
        }
        driverService.checkAvailable(request.driverId(), trip.scheduledDeparture, trip.scheduledArrival);
        vehicleService.assign(vehicle.getId(), new com.fleetsphere.vehicles.dto.VehicleAssignRequest(
                request.driverId(), trip.scheduledDeparture, "Trip " + trip.tripNumber));
        Driver driver = driverService.findEntity(request.driverId());
        trip.vehicle = vehicle;
        trip.driver = driver;
        trip.status = TripStatus.ASSIGNED;
        Trip saved = repository.save(trip);
        notificationService.createForUser(driver.user.getId(), "TRIP_ASSIGNED", "Trip assigned",
                "You have been assigned to trip " + trip.tripNumber, Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "TRIP_STARTED", entityType = "TRIP")
    public TripResponse start(UUID tripId) {
        Trip trip = findEntity(tripId);
        if (trip.status != TripStatus.ASSIGNED) {
            throw new BusinessException("Trip must be assigned before it can start");
        }
        if (trip.driver == null || trip.vehicle == null) {
            throw new BusinessException("Trip must have a driver and vehicle before it can start");
        }
        requireDriverOwnership(trip);
        trip.status = TripStatus.IN_PROGRESS;
        trip.actualDeparture = Instant.now();
        vehicleService.setStatus(trip.vehicle.getId(), VehicleStatus.ASSIGNED);
        return toResponse(repository.save(trip));
    }

    @Audited(action = "TRIP_COMPLETED", entityType = "TRIP")
    public TripResponse complete(UUID tripId, TripCompleteRequest request) {
        Trip trip = findEntity(tripId);
        if (trip.status != TripStatus.IN_PROGRESS) {
            throw new BusinessException("Only an in-progress trip can be completed");
        }
        requireDriverOwnership(trip);
        Instant now = Instant.now();
        trip.actualArrival = now;
        trip.completionNotes = request.notes();
        trip.status = TripStatus.COMPLETED;
        if (trip.vehicle != null) {
            Double finalOdometer = request.actualOdometerKm() != null
                    ? request.actualOdometerKm()
                    : (trip.vehicle.odometerKm == null ? 0D : trip.vehicle.odometerKm) + (trip.distanceKm == null ? 0D : trip.distanceKm);
            vehicleService.updateOdometer(trip.vehicle.getId(), finalOdometer);
            vehicleService.release(trip.vehicle.getId());
            vehicleService.setStatus(trip.vehicle.getId(), VehicleStatus.AVAILABLE);
        }
        boolean onTime = trip.scheduledArrival == null || !now.isAfter(trip.scheduledArrival);
        if (trip.driver != null) {
            driverService.recordCompletion(trip.driver.getId(), onTime);
        }
        Trip saved = repository.save(trip);
        notificationService.createForRoles(List.of(Role.FINANCE_OFFICER, Role.FLEET_MANAGER),
                "TRIP_COMPLETED", "Trip completed", saved.tripNumber + " is ready for settlement",
                Notification.Severity.INFO, saved.getId());
        events.publishEvent(new TripCompletedEvent(saved.getId(),
                saved.vehicle == null ? null : saved.vehicle.getId(),
                saved.driver == null ? null : saved.driver.getId(), onTime));
        return toResponse(saved);
    }

    @Audited(action = "TRIP_CANCELLED", entityType = "TRIP")
    public TripResponse cancel(UUID tripId, TripCancelRequest request) {
        Trip trip = findEntity(tripId);
        if (trip.status == TripStatus.COMPLETED || trip.status == TripStatus.CANCELLED) {
            throw new BusinessException("Completed or cancelled trips cannot be cancelled again");
        }
        trip.status = TripStatus.CANCELLED;
        trip.cancellationReason = request.reason();
        releaseResources(trip);
        Trip saved = repository.save(trip);
        if (trip.driver != null) {
            notificationService.createForUser(trip.driver.user.getId(), "TRIP_CANCELLED", "Trip cancelled",
                    saved.tripNumber + " was cancelled", Notification.Severity.WARNING, saved.getId());
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TripResponse> history(UUID driverId, UUID vehicleId) {
        List<Trip> trips = driverId != null
                ? repository.findByDriverIdOrderByScheduledDepartureDesc(driverId)
                : vehicleId != null
                ? repository.findByVehicleIdOrderByScheduledDepartureDesc(vehicleId)
                : repository.findAll();
        return trips.stream().map(TripService::toResponse).toList();
    }

    private void releaseResources(Trip trip) {
        if (trip.vehicle == null) return;
        try {
            vehicleService.release(trip.vehicle.getId());
        } catch (BusinessException ignored) {
            vehicleService.setStatus(trip.vehicle.getId(), VehicleStatus.AVAILABLE);
        }
        if (trip.driver != null) driverService.setAvailable(trip.driver.getId(), true);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException("Authenticated user not found", HttpStatus.UNAUTHORIZED));
    }

    private void requireDriverOwnership(Trip trip) {
        User actor = currentUser();
        if (actor.role == Role.DRIVER
                && (trip.driver == null || !trip.driver.user.getId().equals(actor.getId()))) {
            throw new BusinessException("Drivers can only operate their own assigned trips", HttpStatus.FORBIDDEN);
        }
    }

    private void validateSchedule(Instant start, Instant end) {
        if (!end.isAfter(start)) {
            throw new BusinessException("Scheduled arrival must be after scheduled departure");
        }
    }

    private String generateTripNumber() {
        return "TRP-" + java.time.Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    public static TripResponse toResponse(Trip trip) {
        return new TripResponse(trip.getId(), trip.tripNumber, trip.title,
                trip.requestedBy == null ? null : trip.requestedBy.getId(),
                trip.requestedBy == null ? null : trip.requestedBy.fullName,
                trip.vehicle == null ? null : trip.vehicle.getId(),
                trip.vehicle == null ? null : trip.vehicle.registrationNumber,
                trip.driver == null ? null : trip.driver.getId(),
                trip.driver == null ? null : trip.driver.user.fullName,
                trip.pickupLocation, trip.destinationLocation, trip.scheduledDeparture, trip.scheduledArrival,
                trip.actualDeparture, trip.actualArrival, trip.distanceKm, trip.status,
                trip.cancellationReason, trip.completionNotes, trip.cargoDescription, trip.getCreatedAt());
    }
}
