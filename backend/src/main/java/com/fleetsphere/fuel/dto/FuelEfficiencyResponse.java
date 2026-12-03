package com.fleetsphere.fuel.dto;

import java.util.UUID;

public record FuelEfficiencyResponse(UUID vehicleId, String registrationNumber, Integer recordCount,
                                     Double totalLiters, Double totalAmount, Double distanceKm,
                                     Double kmPerLiter, Double litersPer100Km, Double averagePricePerLiter) {
}
