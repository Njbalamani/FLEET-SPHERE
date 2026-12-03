package com.fleetsphere.drivers.dto;

import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.drivers.VerificationStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DriverResponse(UUID id, UUID userId, String fullName, String email, String licenseNumber,
                             String licenseIssuer, LocalDate licenseExpiry, VerificationStatus verificationStatus,
                             DriverStatus status, boolean available, Double performanceScore, Integer totalTrips,
                             Integer onTimeDeliveries, LocalDate hireDate, Instant createdAt) {
}
