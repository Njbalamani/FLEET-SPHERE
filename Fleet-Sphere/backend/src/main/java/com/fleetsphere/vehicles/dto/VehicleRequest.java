package com.fleetsphere.vehicles.dto;

import com.fleetsphere.vehicles.VehicleCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record VehicleRequest(
        @NotBlank @Size(min = 17, max = 17) String vin,
        @NotBlank String registrationNumber,
        @NotBlank String make,
        @NotBlank String model,
        @NotNull Integer modelYear,
        @NotNull VehicleCategory category,
        Instant registrationExpiry,
        String insuranceProvider,
        String insurancePolicyNumber,
        Instant insuranceExpiry,
        String color,
        String notes
) {
}
