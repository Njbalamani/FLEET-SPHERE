package com.fleetsphere.fuel;

import java.util.UUID;

public record FuelPurchasedEvent(UUID fuelRecordId, UUID vehicleId, UUID tripId,
                                 java.math.BigDecimal amount, java.time.Instant purchaseDate, String reference) {
}
