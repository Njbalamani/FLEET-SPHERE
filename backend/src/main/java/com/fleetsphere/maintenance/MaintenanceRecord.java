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
@Table(name = "maintenance_records", indexes = {
        @Index(name = "idx_maintenance_record_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_maintenance_service_date", columnList = "service_date")
})
public class MaintenanceRecord extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "repair_request_id")
    public RepairRequest repairRequest;

    @ManyToOne
    @JoinColumn(name = "completed_by_user_id")
    public User completedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_type", nullable = false, length = 40)
    public ServiceType serviceType;

    @Column(name = "service_date", nullable = false)
    public Instant serviceDate;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String description;

    @Column(nullable = false)
    public Double cost = 0D;

    @Column(name = "odometer_km")
    public Double odometerKm;

    @Column(length = 160)
    public String vendor;

    @Column(name = "downtime_minutes", nullable = false)
    public Integer downtimeMinutes = 0;

    public MaintenanceRecord() {
    }
}
