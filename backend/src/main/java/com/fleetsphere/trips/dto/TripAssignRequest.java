package com.fleetsphere.trips.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TripAssignRequest(@NotNull UUID vehicleId, @NotNull UUID driverId) {
}
