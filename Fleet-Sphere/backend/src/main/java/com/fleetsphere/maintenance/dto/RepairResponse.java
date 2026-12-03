package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.MaintenanceStatus;
import com.fleetsphere.maintenance.RepairPriority;

import java.time.Instant;
import java.util.UUID;

public record RepairResponse(UUID id, UUID vehicleId, String registrationNumber, String description,
                             RepairPriority priority, MaintenanceStatus status, UUID assignedToUserId,
                             String assignedToName, Instant requestedAt, Instant resolvedAt) {
}
