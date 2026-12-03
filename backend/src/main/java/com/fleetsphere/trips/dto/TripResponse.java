package com.fleetsphere.trips.dto;

import com.fleetsphere.trips.TripStatus;

import java.time.Instant;
import java.util.UUID;

public record TripResponse(UUID id, String tripNumber, String title, UUID requestedByUserId,
                           String requestedByName, UUID vehicleId, String vehicleRegistration,
                           UUID driverId, String driverName, String pickupLocation, String destinationLocation,
                           Instant scheduledDeparture, Instant scheduledArrival, Instant actualDeparture,
                           Instant actualArrival, Double distanceKm, TripStatus status,
                           String cancellationReason, String completionNotes, String cargoDescription,
                           Instant createdAt) {
}
