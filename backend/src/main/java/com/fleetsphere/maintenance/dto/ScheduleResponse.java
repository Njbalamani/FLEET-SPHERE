package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.MaintenanceStatus;
import com.fleetsphere.maintenance.ServiceType;

import java.time.Instant;
import java.util.UUID;

public record ScheduleResponse(UUID id, UUID vehicleId, String registrationNumber, ServiceType serviceType,
                               Instant dueDate, Double dueOdometerKm, MaintenanceStatus status, String notes,
                               Instant createdAt) {
}
