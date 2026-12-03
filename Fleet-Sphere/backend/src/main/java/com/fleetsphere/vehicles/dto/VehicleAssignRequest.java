package com.fleetsphere.vehicles.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record VehicleAssignRequest(@NotNull UUID driverId, Instant startAt, String notes) {
}
