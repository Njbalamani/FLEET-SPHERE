package com.fleetsphere.trips;

import java.util.UUID;

public record TripCompletedEvent(UUID tripId, UUID vehicleId, UUID driverId, boolean completedOnTime) {
}
