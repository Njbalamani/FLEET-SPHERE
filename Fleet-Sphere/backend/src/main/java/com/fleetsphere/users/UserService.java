package com.fleetsphere.users;

import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.users.dto.CreateUserRequest;
import com.fleetsphere.users.dto.UpdateUserRequest;
import com.fleetsphere.users.dto.UserResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> list(Pageable pageable, Role role, Boolean active, String search) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), value),
                        cb.like(cb.lower(root.get("email")), value),
                        cb.like(cb.lower(cb.coalesce(root.get("employeeCode"), "")), value)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(UserService::toResponse));
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public User find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return repository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    public UserResponse create(CreateUserRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Email already registered", HttpStatus.CONFLICT);
        }
        if (request.employeeCode() != null && repository.existsByEmployeeCode(request.employeeCode())) {
            throw new BusinessException("Employee code already used", HttpStatus.CONFLICT);
        }
        User actor = currentActor();
        if (request.role() == Role.SUPER_ADMIN && (actor == null || actor.role != Role.SUPER_ADMIN)) {
            throw new BusinessException("Only a super administrator can create another super administrator",
                    HttpStatus.FORBIDDEN);
        }
        User user = new User();
        user.email = request.email().trim().toLowerCase();
        user.passwordHash = passwordEncoder.encode(request.password());
        user.fullName = request.fullName().trim();
        user.phone = request.phone();
        user.employeeCode = request.employeeCode();
        user.department = request.department();
        user.jobTitle = request.jobTitle();
        user.role = request.role() == null ? Role.DRIVER : request.role();
        user.active = true;
        return toResponse(repository.save(user));
    }

    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = find(id);
        if (request.email() != null && !request.email().equalsIgnoreCase(user.email)) {
            if (repository.existsByEmailIgnoreCase(request.email())) {
                throw new BusinessException("Email already registered", HttpStatus.CONFLICT);
            }
            user.email = request.email().trim().toLowerCase();
        }
        if (request.fullName() != null) user.fullName = request.fullName();
        if (request.phone() != null) user.phone = request.phone();
        if (request.employeeCode() != null
                && !request.employeeCode().equalsIgnoreCase(user.employeeCode)
                && repository.existsByEmployeeCodeAndIdNot(request.employeeCode(), id)) {
            throw new BusinessException("Employee code already used", HttpStatus.CONFLICT);
        }
        if (request.employeeCode() != null) user.employeeCode = request.employeeCode();
        if (request.department() != null) user.department = request.department();
        if (request.jobTitle() != null) user.jobTitle = request.jobTitle();
        if (request.role() != null && request.role() != user.role) {
            User actor = currentActor();
            if (actor == null || actor.role != Role.SUPER_ADMIN) {
                throw new BusinessException("Only a super administrator can change roles", HttpStatus.FORBIDDEN);
            }
            user.role = request.role();
        }
        if (Boolean.FALSE.equals(request.active())) {
            ensureCanDeactivate(user);
            user.active = false;
        } else if (Boolean.TRUE.equals(request.active())) {
            user.active = true;
        }
        return toResponse(repository.save(user));
    }

    public void deactivate(UUID id) {
        User user = find(id);
        ensureCanDeactivate(user);
        user.active = false;
        repository.save(user);
    }

    private void ensureCanDeactivate(User user) {
        User actor = currentActor();
        if (actor != null && actor.getId().equals(user.getId())) {
            throw new BusinessException("You cannot deactivate your own account", HttpStatus.FORBIDDEN);
        }
        if (user.role == Role.SUPER_ADMIN) {
            if (actor == null || actor.role != Role.SUPER_ADMIN) {
                throw new BusinessException("Only a super administrator can deactivate a super administrator",
                        HttpStatus.FORBIDDEN);
            }
            if (user.active && repository.countByRoleAndActiveTrue(Role.SUPER_ADMIN) <= 1) {
                throw new BusinessException("At least one active super administrator is required", HttpStatus.CONFLICT);
            }
        }
    }

    private User currentActor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return null;
        return repository.findByEmailIgnoreCase(authentication.getName()).orElse(null);
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.email, user.fullName, user.phone, user.employeeCode,
                user.department, user.jobTitle, user.role, user.active, user.lastLoginAt, user.getCreatedAt());
    }
}
