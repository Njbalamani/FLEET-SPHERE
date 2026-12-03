package com.fleetsphere.shipments;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, UUID>, JpaSpecificationExecutor<Shipment> {

    Optional<Shipment> findByTrackingNumberIgnoreCase(String trackingNumber);

    List<Shipment> findByTripId(UUID tripId);

    List<Shipment> findByStatusInAndScheduledDeliveryBefore(List<ShipmentStatus> statuses, Instant before);

    long countByStatus(ShipmentStatus status);

    long countByDeliveredAtBetween(Instant from, Instant to);

    long countByCreatedAtBetween(Instant from, Instant to);
}
