package com.fleetsphere.shipments.dto;

import com.fleetsphere.shipments.ShipmentStatus;

import java.time.Instant;
import java.util.UUID;

public record ShipmentResponse(UUID id, String trackingNumber, UUID customerId, String customerName,
                               UUID tripId, String tripNumber, String origin, String destination,
                               Double weightKg, Instant scheduledDelivery, Instant deliveredAt,
                               ShipmentStatus status, String deliveryConfirmation, String recipientName,
                               Instant createdAt) {
}
