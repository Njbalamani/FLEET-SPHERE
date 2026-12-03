package com.fleetsphere.maintenance.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PartUsageRequest(@NotNull UUID sparePartId, @NotNull Integer quantity) {
}
