package com.fleetsphere.drivers.dto;

import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.drivers.VerificationStatus;
import jakarta.validation.constraints.NotNull;

public record DriverVerificationRequest(@NotNull VerificationStatus verificationStatus, String notes) {
}
