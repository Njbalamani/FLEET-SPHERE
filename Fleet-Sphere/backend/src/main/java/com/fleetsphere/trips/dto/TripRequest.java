package com.fleetsphere.trips.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record TripRequest(
        @NotBlank String title,
        @NotBlank String pickupLocation,
        @NotBlank String destinationLocation,
        @NotNull Instant scheduledDeparture,
        @NotNull Instant scheduledArrival,
        Double distanceKm,
        UUID routeId,
        String cargoDescription
) {
}
