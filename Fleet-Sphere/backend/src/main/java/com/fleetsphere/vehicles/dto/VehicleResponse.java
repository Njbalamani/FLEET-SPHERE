package com.fleetsphere.vehicles.dto;

import com.fleetsphere.vehicles.VehicleCategory;
import com.fleetsphere.vehicles.VehicleStatus;

import java.time.Instant;
import java.util.UUID;

public record VehicleResponse(UUID id, String vin, String registrationNumber, String make, String model,
                              Integer modelYear, VehicleCategory category, VehicleStatus status,
                              Double odometerKm, Instant registrationExpiry, String insuranceProvider,
                              String insurancePolicyNumber, Instant insuranceExpiry, String color,
                              Instant createdAt) {
}
