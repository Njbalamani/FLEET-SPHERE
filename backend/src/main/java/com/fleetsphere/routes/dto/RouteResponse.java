package com.fleetsphere.routes.dto;

import com.fleetsphere.routes.RouteStatus;

import java.time.Instant;
import java.util.UUID;

public record RouteResponse(UUID id, String routeNumber, String name, String origin, String destination,
                            Double originLatitude, Double originLongitude, Double destinationLatitude,
                            Double destinationLongitude, Double distanceKm, Integer estimatedMinutes,
                            Double tollCost, RouteStatus status, String waypoints, Instant createdAt) {
}
