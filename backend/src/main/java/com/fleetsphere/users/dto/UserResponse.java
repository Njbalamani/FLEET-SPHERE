package com.fleetsphere.users.dto;

import com.fleetsphere.users.Role;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String email, String fullName, String phone, String employeeCode,
                           String department, String jobTitle, Role role, boolean active,
                           Instant lastLoginAt, Instant createdAt) {
}
