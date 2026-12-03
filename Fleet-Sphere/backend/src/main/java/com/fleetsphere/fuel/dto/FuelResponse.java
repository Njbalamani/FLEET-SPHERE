package com.fleetsphere.fuel.dto;

import java.time.Instant;
import java.util.UUID;

public record FuelResponse(UUID id, UUID vehicleId, String vehicleRegistration, UUID tripId,
                           Instant purchaseDate, Double liters, Double pricePerLiter, Double amount,
                           Double odometerKm, String station, String paymentReference, Instant createdAt) {
}
