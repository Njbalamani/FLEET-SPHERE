package com.fleetsphere.routes;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.vehicles.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "gps_positions", indexes = {
        @Index(name = "idx_gps_vehicle_time", columnList = "vehicle_id,recorded_at"),
        @Index(name = "idx_gps_trip", columnList = "trip_id")
})
public class GpsPosition extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @ManyToOne
    @JoinColumn(name = "route_id")
    public Route route;

    @Column(nullable = false)
    public Double latitude;

    @Column(nullable = false)
    public Double longitude;

    @Column(name = "speed_kph")
    public Double speedKph;

    @Column(name = "heading_degrees")
    public Double headingDegrees;

    @Column(name = "recorded_at", nullable = false)
    public Instant recordedAt;

    @Column(nullable = false)
    public boolean simulated = true;

    public GpsPosition() {
    }
}
