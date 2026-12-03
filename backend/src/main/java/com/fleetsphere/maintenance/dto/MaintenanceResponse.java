package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.ServiceType;

import java.time.Instant;
import java.util.UUID;

public record MaintenanceResponse(UUID id, UUID vehicleId, String registrationNumber, UUID repairRequestId,
                                  ServiceType serviceType, Instant serviceDate, String description, Double cost,
                                  Double odometerKm, String vendor, Integer downtimeMinutes,
                                  UUID completedByUserId, Instant createdAt) {
}
