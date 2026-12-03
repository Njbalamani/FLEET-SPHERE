package com.fleetsphere.routes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SimulationRequest(@NotNull UUID vehicleId, UUID tripId, UUID routeId,
                                @NotNull @DecimalMin("0") @DecimalMax("1") Double progress,
                                Double speedKph) {
}
