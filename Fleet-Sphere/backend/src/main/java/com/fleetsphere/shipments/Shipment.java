package com.fleetsphere.shipments;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.customers.Customer;
import com.fleetsphere.trips.Trip;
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
@Table(name = "shipments", indexes = {
        @Index(name = "idx_shipment_tracking", columnList = "tracking_number"),
        @Index(name = "idx_shipment_status", columnList = "status"),
        @Index(name = "idx_shipment_customer", columnList = "customer_id"),
        @Index(name = "idx_shipment_trip", columnList = "trip_id")
})
public class Shipment extends BaseEntity {

    @Column(name = "tracking_number", nullable = false, unique = true, length = 50)
    public String trackingNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    public Customer customer;

    @ManyToOne
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @Column(nullable = false, length = 255)
    public String origin;

    @Column(nullable = false, length = 255)
    public String destination;

    @Column(name = "weight_kg")
    public Double weightKg;

    @Column(name = "scheduled_delivery")
    public Instant scheduledDelivery;

    @Column(name = "delivered_at")
    public Instant deliveredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public ShipmentStatus status = ShipmentStatus.REGISTERED;

    @Column(name = "delivery_confirmation", length = 160)
    public String deliveryConfirmation;

    @Column(name = "delivery_notes", columnDefinition = "TEXT")
    public String deliveryNotes;

    @Column(name = "recipient_name", length = 160)
    public String recipientName;

    public Shipment() {
    }
}
