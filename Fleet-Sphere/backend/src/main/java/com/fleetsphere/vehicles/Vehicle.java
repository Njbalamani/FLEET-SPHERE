package com.fleetsphere.vehicles;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "vehicles", indexes = {
        @Index(name = "idx_vehicle_status", columnList = "status"),
        @Index(name = "idx_vehicle_category", columnList = "category"),
        @Index(name = "idx_vehicle_registration", columnList = "registration_number")
})
public class Vehicle extends BaseEntity {

    @Column(nullable = false, unique = true, length = 17)
    public String vin;

    @Column(name = "registration_number", nullable = false, unique = true, length = 40)
    public String registrationNumber;

    @Column(nullable = false, length = 80)
    public String make;

    @Column(nullable = false, length = 80)
    public String model;

    @Column(name = "model_year", nullable = false)
    public Integer modelYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public VehicleCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public VehicleStatus status = VehicleStatus.AVAILABLE;

    @Column(name = "odometer_km", nullable = false)
    public Double odometerKm = 0D;

    @Column(name = "registration_expiry")
    public Instant registrationExpiry;

    @Column(name = "insurance_provider", length = 120)
    public String insuranceProvider;

    @Column(name = "insurance_policy_number", length = 80)
    public String insurancePolicyNumber;

    @Column(name = "insurance_expiry")
    public Instant insuranceExpiry;

    @Column(length = 30)
    public String color;

    @Column(columnDefinition = "TEXT")
    public String notes;

    public Vehicle() {
    }
}
