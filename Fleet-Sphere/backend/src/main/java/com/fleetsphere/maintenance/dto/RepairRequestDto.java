package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.RepairPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RepairRequestDto(@NotNull UUID vehicleId, @NotBlank String description,
                               RepairPriority priority) {
}
