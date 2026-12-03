package com.fleetsphere.vehicles.dto;

import com.fleetsphere.vehicles.VehicleStatus;
import jakarta.validation.constraints.NotNull;

public record VehicleStatusRequest(@NotNull VehicleStatus status) {
}
