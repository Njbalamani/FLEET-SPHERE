package com.fleetsphere.maintenance;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MaintenanceCompletedEvent(UUID maintenanceRecordId, UUID vehicleId, BigDecimal amount,
                                        Instant serviceDate, String reference) {
}
