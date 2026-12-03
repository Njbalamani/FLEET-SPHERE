package com.fleetsphere.users;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_role", columnList = "role"),
        @Index(name = "idx_users_active", columnList = "active")
})
public class User extends BaseEntity {

    @Column(nullable = false, unique = true, length = 160)
    public String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    public String passwordHash;

    @Column(name = "full_name", nullable = false, length = 160)
    public String fullName;

    @Column(length = 40)
    public String phone;

    @Column(name = "employee_code", unique = true, length = 40)
    public String employeeCode;

    @Column(length = 100)
    public String department;

    @Column(name = "job_title", length = 100)
    public String jobTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    public Role role;

    @Column(nullable = false)
    public boolean active = true;

    @Column(name = "last_login_at")
    public Instant lastLoginAt;

    public User() {
    }
}
