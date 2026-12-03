package com.fleetsphere.auth.dto;

import com.fleetsphere.users.dto.UserResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresInMs, UserResponse user) {
}
