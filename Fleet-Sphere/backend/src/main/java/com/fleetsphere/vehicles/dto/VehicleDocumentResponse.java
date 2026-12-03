package com.fleetsphere.vehicles.dto;

import com.fleetsphere.vehicles.VehicleDocument;

import java.time.Instant;
import java.util.UUID;

public record VehicleDocumentResponse(UUID id, UUID vehicleId, VehicleDocument.DocumentType documentType,
                                      String documentNumber, Instant issueDate, Instant expiryDate,
                                      String originalName, String contentType, String uploadedBy,
                                      Instant createdAt) {
}
