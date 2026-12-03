package com.fleetsphere.fuel;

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
import java.util.UUID;

@Entity
@Table(name = "fuel_records", indexes = {
        @Index(name = "idx_fuel_vehicle_date", columnList = "vehicle_id,purchase_date"),
        @Index(name = "idx_fuel_trip", columnList = "trip_id")
})
public class FuelRecord extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @Column(name = "purchase_date", nullable = false)
    public Instant purchaseDate;

    @Column(nullable = false)
    public Double liters;

    @Column(name = "price_per_liter", nullable = false)
    public Double pricePerLiter;

    @Column(nullable = false)
    public Double amount;

    @Column(name = "odometer_km")
    public Double odometerKm;

    @Column(length = 160)
    public String station;

    @Column(name = "payment_reference", length = 120)
    public String paymentReference;

    @Column(columnDefinition = "TEXT")
    public String notes;

    public FuelRecord() {
    }
}
