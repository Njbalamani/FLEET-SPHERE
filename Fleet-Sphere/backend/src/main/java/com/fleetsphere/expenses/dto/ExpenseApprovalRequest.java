package com.fleetsphere.expenses.dto;

import jakarta.validation.constraints.NotNull;

public record ExpenseApprovalRequest(@NotNull Boolean approved, String reason) {
}
