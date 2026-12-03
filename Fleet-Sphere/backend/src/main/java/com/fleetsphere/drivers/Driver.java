package com.fleetsphere.drivers;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "drivers", indexes = {
        @Index(name = "idx_driver_license", columnList = "license_number"),
        @Index(name = "idx_driver_status", columnList = "status"),
        @Index(name = "idx_driver_available", columnList = "available")
})
public class Driver extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    public User user;

    @Column(name = "license_number", nullable = false, unique = true, length = 60)
    public String licenseNumber;

    @Column(name = "license_issuer", length = 120)
    public String licenseIssuer;

    @Column(name = "license_expiry", nullable = false)
    public LocalDate licenseExpiry;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    public VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public DriverStatus status = DriverStatus.ACTIVE;

    @Column(nullable = false)
    public boolean available = true;

    @Column(name = "performance_score")
    public Double performanceScore = 100D;

    @Column(name = "total_trips", nullable = false)
    public Integer totalTrips = 0;

    @Column(name = "on_time_deliveries", nullable = false)
    public Integer onTimeDeliveries = 0;

    @Column(name = "hire_date")
    public LocalDate hireDate;

    @Column(name = "verified_at")
    public Instant verifiedAt;

    @Column(columnDefinition = "TEXT")
    public String notes;

    public Driver() {
    }
}
