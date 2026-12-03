package com.fleetsphere.drivers.dto;

import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.drivers.VerificationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DriverRequest(
        @NotNull UUID userId,
        @NotBlank String licenseNumber,
        String licenseIssuer,
        @NotNull LocalDate licenseExpiry,
        LocalDate hireDate,
        String notes
) {
}
