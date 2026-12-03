package com.fleetsphere.maintenance;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.users.User;
import com.fleetsphere.vehicles.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "repair_requests", indexes = {
        @Index(name = "idx_repair_status", columnList = "status"),
        @Index(name = "idx_repair_vehicle", columnList = "vehicle_id")
})
public class RepairRequest extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "requested_by_user_id")
    public User requestedBy;

    @ManyToOne
    @JoinColumn(name = "assigned_to_user_id")
    public User assignedTo;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public RepairPriority priority = RepairPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public MaintenanceStatus status = MaintenanceStatus.PENDING;

    @Column(name = "requested_at", nullable = false)
    public Instant requestedAt;

    @Column(name = "resolved_at")
    public Instant resolvedAt;

    public RepairRequest() {
    }
}
