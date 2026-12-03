package com.fleetsphere.shipments.dto;

import jakarta.validation.constraints.NotBlank;

public record DeliveryConfirmRequest(@NotBlank String recipientName, String confirmationCode, String notes) {
}
