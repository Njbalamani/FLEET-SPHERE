package com.fleetsphere.routes.dto;

import java.time.Instant;
import java.util.UUID;

public record GpsResponse(UUID id, UUID vehicleId, UUID tripId, UUID routeId, Double latitude, Double longitude,
                          Double speedKph, Double headingDegrees, Instant recordedAt, boolean simulated) {
}
