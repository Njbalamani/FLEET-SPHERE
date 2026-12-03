package com.fleetsphere.drivers.dto;

import com.fleetsphere.drivers.DriverStatus;
import jakarta.validation.constraints.NotNull;

public record DriverStatusRequest(@NotNull DriverStatus status) {
}
