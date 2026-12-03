package com.fleetsphere.users.dto;

import com.fleetsphere.users.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Email String email,
        String fullName,
        String phone,
        String employeeCode,
        String department,
        String jobTitle,
        Role role,
        Boolean active
) {
}
