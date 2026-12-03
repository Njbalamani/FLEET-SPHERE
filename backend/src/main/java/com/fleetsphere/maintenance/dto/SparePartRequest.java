package com.fleetsphere.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SparePartRequest(@NotBlank String sku, @NotBlank String name,
                               @NotNull Integer quantityInStock, @NotNull Double unitCost,
                               @NotNull Integer reorderLevel) {
}
