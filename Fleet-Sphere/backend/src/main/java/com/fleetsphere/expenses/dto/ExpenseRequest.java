package com.fleetsphere.expenses.dto;

import com.fleetsphere.expenses.ExpenseCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExpenseRequest(@NotNull ExpenseCategory category, @NotNull @DecimalMin("0.01") BigDecimal amount,
                             Instant expenseDate, @NotBlank String description, UUID vehicleId,
                             UUID tripId, UUID driverId, String receiptPath) {
}
