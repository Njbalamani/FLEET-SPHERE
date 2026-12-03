package com.fleetsphere.routes.dto;

import java.util.UUID;

public record RouteComparisonResponse(UUID routeId, String routeNumber, String name, Double distanceKm,
                                      Integer estimatedMinutes, Double tollCost, Double costPerKm) {
}
