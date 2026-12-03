package com.fleetsphere.drivers;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "driver_activities", indexes = {
        @Index(name = "idx_driver_activity_driver", columnList = "driver_id"),
        @Index(name = "idx_driver_activity_time", columnList = "occurred_at")
})
public class DriverActivity extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    public Driver driver;

    @Column(nullable = false, length = 60)
    public String type;

    @Column(nullable = false, columnDefinition = "TEXT")
    public String description;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;

    public DriverActivity() {
    }
}
