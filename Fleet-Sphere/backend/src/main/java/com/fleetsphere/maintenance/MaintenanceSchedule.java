package com.fleetsphere.maintenance;

import com.fleetsphere.common.BaseEntity;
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
@Table(name = "maintenance_schedules", indexes = {
        @Index(name = "idx_maintenance_due_date", columnList = "due_date"),
        @Index(name = "idx_maintenance_vehicle", columnList = "vehicle_id")
})
public class MaintenanceSchedule extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false, length = 40)
    public ServiceType serviceType;

    @Column(name = "due_date", nullable = false)
    public Instant dueDate;

    @Column(name = "due_odometer_km")
    public Double dueOdometerKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public MaintenanceStatus status = MaintenanceStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    public String notes;

    public MaintenanceSchedule() {
    }
}
