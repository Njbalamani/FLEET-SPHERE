package com.fleetsphere.expenses.dto;

import com.fleetsphere.expenses.ExpenseCategory;
import com.fleetsphere.expenses.ExpenseStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExpenseResponse(UUID id, ExpenseCategory category, BigDecimal amount, Instant expenseDate,
                              String description, UUID vehicleId, UUID tripId, UUID driverId,
                              UUID submittedByUserId, ExpenseStatus status, UUID approvedByUserId,
                              Instant approvedAt, String rejectionReason, Instant createdAt) {
}
