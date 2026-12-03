package com.fleetsphere.maintenance.dto;

import com.fleetsphere.maintenance.ServiceType;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CompleteRepairRequest(@NotNull UUID repairRequestId, @NotNull ServiceType serviceType,
                                    @NotNull String description, @NotNull Double cost,
                                    Instant serviceDate, Double odometerKm, String vendor,
                                    Integer downtimeMinutes, List<PartUsageRequest> parts) {
}
