package com.fleetsphere.drivers.dto;

import java.time.Instant;
import java.util.UUID;

public record DriverActivityResponse(UUID id, UUID driverId, String type, String description, Instant occurredAt) {
}
