package com.fleetsphere.users.dto;

import com.fleetsphere.users.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 120) String password,
        @NotBlank String fullName,
        String phone,
        String employeeCode,
        String department,
        String jobTitle,
        Role role
) {
}
