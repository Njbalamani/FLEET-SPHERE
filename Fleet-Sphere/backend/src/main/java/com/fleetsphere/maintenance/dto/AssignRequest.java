package com.fleetsphere.maintenance.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignRequest(@NotNull UUID userId) {
}
