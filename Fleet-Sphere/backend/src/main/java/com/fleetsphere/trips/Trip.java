package com.fleetsphere.trips;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.drivers.Driver;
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
@Table(name = "trips", indexes = {
        @Index(name = "idx_trip_number", columnList = "trip_number"),
        @Index(name = "idx_trip_status", columnList = "status"),
        @Index(name = "idx_trip_schedule", columnList = "scheduled_departure,scheduled_arrival"),
        @Index(name = "idx_trip_driver", columnList = "driver_id"),
        @Index(name = "idx_trip_vehicle", columnList = "vehicle_id")
})
public class Trip extends BaseEntity {

    @Column(name = "trip_number", nullable = false, unique = true, length = 40)
    public String tripNumber;

    @Column(nullable = false, length = 160)
    public String title;

    @ManyToOne(optional = false)
    @JoinColumn(name = "requested_by_user_id", nullable = false)
    public User requestedBy;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "driver_id")
    public Driver driver;

    @Column(name = "pickup_location", nullable = false, length = 255)
    public String pickupLocation;

    @Column(name = "destination_location", nullable = false, length = 255)
    public String destinationLocation;

    @Column(name = "scheduled_departure", nullable = false)
    public Instant scheduledDeparture;

    @Column(name = "scheduled_arrival", nullable = false)
    public Instant scheduledArrival;

    @Column(name = "actual_departure")
    public Instant actualDeparture;

    @Column(name = "actual_arrival")
    public Instant actualArrival;

    @Column(name = "distance_km")
    public Double distanceKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public TripStatus status = TripStatus.REQUESTED;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    public String cancellationReason;

    @Column(name = "completion_notes", columnDefinition = "TEXT")
    public String completionNotes;

    @Column(name = "cargo_description", columnDefinition = "TEXT")
    public String cargoDescription;

    public Trip() {
    }
}
