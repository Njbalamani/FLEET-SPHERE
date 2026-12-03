package com.fleetsphere.invoices.dto;

import com.fleetsphere.invoices.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(UUID id, String invoiceNumber, UUID customerId, String customerName,
                              UUID tripId, UUID shipmentId, Instant issueDate, Instant dueDate,
                              BigDecimal subtotal, BigDecimal taxAmount, BigDecimal totalAmount,
                              BigDecimal paidAmount, InvoiceStatus status, String notes,
                              List<InvoiceLineResponse> lines, Instant createdAt) {
}
