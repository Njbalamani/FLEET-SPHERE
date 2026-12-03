package com.fleetsphere.shipments.dto;

import com.fleetsphere.shipments.ShipmentStatus;
import jakarta.validation.constraints.NotNull;

public record ShipmentStatusRequest(@NotNull ShipmentStatus status) {
}
