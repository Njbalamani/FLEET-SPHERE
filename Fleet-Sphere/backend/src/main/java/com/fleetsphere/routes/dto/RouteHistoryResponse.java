package com.fleetsphere.routes.dto;

import java.time.Instant;
import java.util.UUID;

public record RouteHistoryResponse(UUID id, UUID routeId, Double distanceKm, Integer estimatedMinutes,
                                   String changeDescription, Instant createdAt) {
}
