package com.fleetsphere.routes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record GpsRequest(@NotNull UUID vehicleId, UUID tripId, UUID routeId,
                         @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
                         @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
                         Double speedKph, Double headingDegrees, Instant recordedAt) {
}
