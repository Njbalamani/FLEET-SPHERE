package com.fleetsphere.invoices.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceLineResponse(UUID id, String description, Double quantity, BigDecimal unitPrice,
                                  BigDecimal lineTotal) {
}
