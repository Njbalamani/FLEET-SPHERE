package com.fleetsphere.maintenance.dto;

import java.util.UUID;

public record SparePartResponse(UUID id, String sku, String name, Integer quantityInStock,
                                Double unitCost, Integer reorderLevel) {
}
