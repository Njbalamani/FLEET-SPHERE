package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.ServiceType;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record ScheduleRequest(@NotNull UUID vehicleId, @NotNull ServiceType serviceType,
                              @NotNull Instant dueDate, Double dueOdometerKm, String notes) {
}
