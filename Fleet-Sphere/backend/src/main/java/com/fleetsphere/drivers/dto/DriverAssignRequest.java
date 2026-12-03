package com.fleetsphere.drivers.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DriverAssignRequest(@NotNull UUID vehicleId) {
}
