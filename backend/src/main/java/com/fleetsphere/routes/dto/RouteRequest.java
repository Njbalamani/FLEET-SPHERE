package com.fleetsphere.routes.dto;

import com.fleetsphere.routes.RouteStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RouteRequest(
        @NotBlank String name,
        @NotBlank String origin,
        @NotBlank String destination,
        Double originLatitude,
        Double originLongitude,
        Double destinationLatitude,
        Double destinationLongitude,
        @NotNull @DecimalMin("0.1") Double distanceKm,
        @NotNull @Min(1) Integer estimatedMinutes,
        Double tollCost,
        RouteStatus status,
        String waypoints,
        String notes
) {
}
