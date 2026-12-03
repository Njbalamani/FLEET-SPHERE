package com.fleetsphere.vehicles.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record VehicleAssignmentResponse(UUID id, UUID vehicleId, UUID driverId, String driverName,
                                        Instant startAt, Instant endAt, boolean active, String notes) {
}
