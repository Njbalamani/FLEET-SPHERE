package com.fleetsphere.shipments;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.customers.Customer;
import com.fleetsphere.customers.CustomerRepository;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.roles.Roles;
import com.fleetsphere.shipments.dto.DeliveryConfirmRequest;
import com.fleetsphere.shipments.dto.ShipmentAssignRequest;
import com.fleetsphere.shipments.dto.ShipmentRequest;
import com.fleetsphere.shipments.dto.ShipmentResponse;
import com.fleetsphere.shipments.dto.ShipmentStatusRequest;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripCompletedEvent;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.trips.TripStatus;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ShipmentService {

    private final ShipmentRepository repository;
    private final CustomerRepository customerRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ShipmentService(ShipmentRepository repository, CustomerRepository customerRepository,
                           TripRepository tripRepository, UserRepository userRepository,
                           NotificationService notificationService) {
        this.repository = repository;
        this.customerRepository = customerRepository;
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ShipmentResponse> list(Pageable pageable, ShipmentStatus status, UUID tripId,
                                                String search) {
        Specification<Shipment> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (tripId != null) predicates.add(cb.equal(root.get("trip").get("id"), tripId));
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("trackingNumber")), value),
                        cb.like(cb.lower(root.get("customer").get("name")), value),
                        cb.like(cb.lower(root.get("destination")), value)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(ShipmentService::toResponse));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse track(String trackingNumber) {
        return toResponse(repository.findByTrackingNumberIgnoreCase(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found: " + trackingNumber)));
    }

    @Audited(action = "SHIPMENT_REGISTERED", entityType = "SHIPMENT")
    public ShipmentResponse register(ShipmentRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + request.customerId()));
        Shipment shipment = new Shipment();
        shipment.trackingNumber = generateTrackingNumber();
        shipment.customer = customer;
        shipment.origin = request.origin();
        shipment.destination = request.destination();
        shipment.weightKg = request.weightKg();
        shipment.scheduledDelivery = request.scheduledDelivery();
        shipment.deliveryNotes = request.notes();
        shipment.status = ShipmentStatus.REGISTERED;
        Shipment saved = repository.save(shipment);
        notificationService.createForRoles(Roles.OPERATIONS, "SHIPMENT_REGISTERED", "Shipment registered",
                saved.trackingNumber + " to " + saved.destination, Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "SHIPMENT_ASSIGNED", entityType = "SHIPMENT")
    public ShipmentResponse assign(UUID shipmentId, ShipmentAssignRequest request) {
        Shipment shipment = find(shipmentId);
        if (shipment.status == ShipmentStatus.DELIVERED || shipment.status == ShipmentStatus.CANCELLED) {
            throw new BusinessException("Delivered or cancelled shipments cannot be reassigned");
        }
        Trip trip = tripRepository.findById(request.tripId())
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found: " + request.tripId()));
        if (trip.status == TripStatus.COMPLETED || trip.status == TripStatus.CANCELLED) {
            throw new BusinessException("Trip is not active");
        }
        shipment.trip = trip;
        shipment.status = ShipmentStatus.ASSIGNED;
        return toResponse(repository.save(shipment));
    }

    @Audited(action = "SHIPMENT_STATUS_CHANGED", entityType = "SHIPMENT")
    public ShipmentResponse updateStatus(UUID shipmentId, ShipmentStatusRequest request) {
        Shipment shipment = find(shipmentId);
        if (shipment.status == ShipmentStatus.DELIVERED) {
            throw new BusinessException("Delivered shipment status cannot be changed");
        }
        requireDriverOwnership(shipment);
        if (!canTransition(shipment.status, request.status())) {
            throw new BusinessException("Invalid shipment transition from " + shipment.status
                    + " to " + request.status());
        }
        shipment.status = request.status();
        return toResponse(repository.save(shipment));
    }

    @Audited(action = "DELIVERY_CONFIRMED", entityType = "SHIPMENT")
    public ShipmentResponse confirmDelivery(UUID shipmentId, DeliveryConfirmRequest request) {
        Shipment shipment = find(shipmentId);
        if (shipment.status != ShipmentStatus.OUT_FOR_DELIVERY && shipment.status != ShipmentStatus.DELAYED) {
            throw new BusinessException("Shipment must be out for delivery before confirmation");
        }
        requireDriverOwnership(shipment);
        shipment.status = ShipmentStatus.DELIVERED;
        shipment.deliveredAt = Instant.now();
        shipment.recipientName = request.recipientName();
        shipment.deliveryConfirmation = request.confirmationCode() == null
                ? "CONF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : request.confirmationCode();
        if (request.notes() != null) shipment.deliveryNotes = request.notes();
        Shipment saved = repository.save(shipment);
        notificationService.createForRoles(Roles.OPERATIONS, "DELIVERY_CONFIRMED", "Delivery confirmed",
                saved.trackingNumber + " delivered to " + request.recipientName(),
                Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @EventListener
    public void onTripCompleted(TripCompletedEvent event) {
        if (event.tripId() == null) return;
        for (Shipment shipment : repository.findByTripId(event.tripId())) {
            if (shipment.status != ShipmentStatus.DELIVERED && shipment.status != ShipmentStatus.CANCELLED) {
                shipment.status = ShipmentStatus.OUT_FOR_DELIVERY;
                repository.save(shipment);
            }
        }
    }

    @Scheduled(fixedDelayString = "PT15M")
    public void notifyDelayedShipments() {
        List<Shipment> delayed = repository.findByStatusInAndScheduledDeliveryBefore(
                List.of(ShipmentStatus.REGISTERED, ShipmentStatus.ASSIGNED, ShipmentStatus.PICKED_UP,
                        ShipmentStatus.IN_TRANSIT, ShipmentStatus.OUT_FOR_DELIVERY), Instant.now());
        for (Shipment shipment : delayed) {
            if (shipment.status != ShipmentStatus.DELAYED) {
                shipment.status = ShipmentStatus.DELAYED;
                repository.save(shipment);
                notificationService.createForRoles(Roles.OPERATIONS, "SHIPMENT_DELAYED", "Delayed delivery",
                        shipment.trackingNumber + " is past its scheduled delivery",
                        Notification.Severity.WARNING, shipment.getId());
            }
        }
    }

    private Shipment find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found: " + id));
    }

    private boolean canTransition(ShipmentStatus from, ShipmentStatus to) {
        return switch (from) {
            case REGISTERED -> to == ShipmentStatus.ASSIGNED || to == ShipmentStatus.PICKED_UP
                    || to == ShipmentStatus.CANCELLED;
            case ASSIGNED -> to == ShipmentStatus.PICKED_UP || to == ShipmentStatus.CANCELLED;
            case PICKED_UP -> to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.CANCELLED;
            case IN_TRANSIT -> to == ShipmentStatus.OUT_FOR_DELIVERY || to == ShipmentStatus.DELAYED
                    || to == ShipmentStatus.CANCELLED;
            case OUT_FOR_DELIVERY -> to == ShipmentStatus.DELIVERED || to == ShipmentStatus.DELAYED
                    || to == ShipmentStatus.CANCELLED;
            case DELAYED -> to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.OUT_FOR_DELIVERY
                    || to == ShipmentStatus.CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    private void requireDriverOwnership(Shipment shipment) {
        User actor = currentUser();
        if (actor == null || actor.role != Role.DRIVER) return;
        if (shipment.trip == null || shipment.trip.driver == null
                || !shipment.trip.driver.user.getId().equals(actor.getId())) {
            throw new BusinessException("Drivers can only update shipments on their assigned trip",
                    HttpStatus.FORBIDDEN);
        }
    }

    private User currentUser() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return null;
        return userRepository.findByEmailIgnoreCase(authentication.getName()).orElse(null);
    }

    private String generateTrackingNumber() {
        return "FS-" + java.time.Year.now().getValue() + "-" + UUID.randomUUID().toString()
                .substring(0, 10).toUpperCase();
    }

    public static ShipmentResponse toResponse(Shipment shipment) {
        return new ShipmentResponse(shipment.getId(), shipment.trackingNumber, shipment.customer.getId(),
                shipment.customer.name, shipment.trip == null ? null : shipment.trip.getId(),
                shipment.trip == null ? null : shipment.trip.tripNumber, shipment.origin, shipment.destination,
                shipment.weightKg, shipment.scheduledDelivery, shipment.deliveredAt, shipment.status,
                shipment.deliveryConfirmation, shipment.recipientName, shipment.getCreatedAt());
    }
}
