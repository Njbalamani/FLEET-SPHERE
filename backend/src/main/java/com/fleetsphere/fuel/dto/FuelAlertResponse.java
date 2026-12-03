package com.fleetsphere.fuel.dto;

import java.util.UUID;

public record FuelAlertResponse(UUID id, UUID vehicleId, String vehicleRegistration, String type,
                                String message, Double observedValue, Double thresholdValue,
                                boolean acknowledged, java.time.Instant occurredAt) {
}
