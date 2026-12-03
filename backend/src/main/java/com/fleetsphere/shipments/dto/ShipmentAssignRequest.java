package com.fleetsphere.shipments.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ShipmentAssignRequest(@NotNull UUID tripId) {
}
