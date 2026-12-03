package com.fleetsphere.vehicles;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.drivers.Driver;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "vehicle_assignments", indexes = {
        @Index(name = "idx_vehicle_assignment_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_vehicle_assignment_active", columnList = "active")
})
public class VehicleAssignment extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    public Driver driver;

    @Column(name = "start_at", nullable = false)
    public Instant startAt;

    @Column(name = "end_at")
    public Instant endAt;

    @Column(nullable = false)
    public boolean active = true;

    @Column(length = 255)
    public String notes;

    public VehicleAssignment() {
    }
}
