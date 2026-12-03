package com.fleetsphere.invoices.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record InvoiceLineRequest(@NotBlank String description, @NotNull @DecimalMin("0.01") Double quantity,
                                 @NotNull @DecimalMin("0.01") BigDecimal unitPrice) {
}
