package com.fleetsphere.fuel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record FuelRequest(@NotNull UUID vehicleId, UUID tripId, Instant purchaseDate,
                          @NotNull @DecimalMin("0.01") Double liters,
                          @NotNull @DecimalMin("0.01") Double pricePerLiter,
                          Double amount, Double odometerKm, String station,
                          String paymentReference, String notes) {
}
