package com.fleetsphere.invoices.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InvoiceRequest(@NotNull UUID customerId, UUID tripId, UUID shipmentId,
                             Instant issueDate, Instant dueDate,
                             @DecimalMin("0") @DecimalMax("1") Double taxRate,
                             String notes, List<InvoiceLineRequest> lines) {
}
