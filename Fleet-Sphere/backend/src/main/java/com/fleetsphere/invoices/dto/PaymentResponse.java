package com.fleetsphere.invoices.dto;

import com.fleetsphere.invoices.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(UUID id, UUID invoiceId, BigDecimal amount, PaymentMethod method,
                              Instant paidAt, String reference, Instant createdAt) {
}
