package com.fleetsphere.auth;

import com.fleetsphere.common.ApiResponse;
import com.fleetsphere.security.JwtService;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.users.UserService;
import com.fleetsphere.users.dto.UserResponse;
import com.fleetsphere.auth.dto.AuthResponse;
import com.fleetsphere.auth.dto.LoginRequest;
import com.fleetsphere.auth.dto.RegisterRequest;
import com.fleetsphere.common.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse register(@Valid RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Email already registered", HttpStatus.CONFLICT);
        }
        User user = new User();
        user.email = request.email().trim().toLowerCase();
        user.passwordHash = passwordEncoder.encode(request.password());
        user.fullName = request.fullName().trim();
        user.phone = request.phone();
        user.role = Role.DRIVER;
        user.active = true;
        User saved = userRepository.save(user);
        return UserService.toResponse(saved);
    }

    public User currentUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException("Authenticated user not found", HttpStatus.UNAUTHORIZED));
    }

    public AuthResponse login(@Valid LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BusinessException("Invalid email or password", HttpStatus.UNAUTHORIZED));
        if (!user.active) {
            throw new BusinessException("Account is disabled", HttpStatus.FORBIDDEN);
        }
        if (!passwordEncoder.matches(request.password(), user.passwordHash)) {
            throw new BusinessException("Invalid email or password", HttpStatus.UNAUTHORIZED);
        }
        user.lastLoginAt = Instant.now();
        userRepository.save(user);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserService.toResponse(user));
    }
}
