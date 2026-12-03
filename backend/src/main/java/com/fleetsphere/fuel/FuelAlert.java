package com.fleetsphere.fuel;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.vehicles.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fuel_alerts", indexes = {
        @Index(name = "idx_fuel_alert_vehicle", columnList = "vehicle_id")
})
public class FuelAlert extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "fuel_record_id")
    public FuelRecord fuelRecord;

    @Column(nullable = false, length = 120)
    public String type;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String message;

    @Column(name = "observed_value")
    public Double observedValue;

    @Column(name = "threshold_value")
    public Double thresholdValue;

    @Column(name = "acknowledged", nullable = false)
    public boolean acknowledged;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;

    public FuelAlert() {
    }
}
