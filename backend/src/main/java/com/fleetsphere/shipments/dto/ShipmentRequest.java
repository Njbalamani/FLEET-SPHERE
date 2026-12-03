package com.fleetsphere.shipments.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record ShipmentRequest(@NotNull UUID customerId, @NotBlank String origin,
                              @NotBlank String destination, Double weightKg,
                              Instant scheduledDelivery, String notes) {
}
