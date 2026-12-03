package com.fleetsphere.trips.dto;

import java.time.Instant;

public record TripCompleteRequest(Double actualOdometerKm, String notes) {
}
