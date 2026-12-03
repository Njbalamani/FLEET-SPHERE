package com.fleetsphere.customers.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID id, String name, String email, String phone, String address,
                               String company, boolean active, Instant createdAt) {
}
