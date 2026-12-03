package com.fleetsphere.trips.dto;

import jakarta.validation.constraints.NotBlank;

public record TripCancelRequest(@NotBlank String reason) {
}
