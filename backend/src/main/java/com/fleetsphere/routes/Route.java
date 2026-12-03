package com.fleetsphere.routes;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "routes", indexes = {
        @Index(name = "idx_route_number", columnList = "route_number"),
        @Index(name = "idx_route_status", columnList = "status")
})
public class Route extends BaseEntity {

    @Column(name = "route_number", nullable = false, unique = true, length = 40)
    public String routeNumber;

    @Column(nullable = false, length = 160)
    public String name;

    @Column(nullable = false, length = 255)
    public String origin;

    @Column(nullable = false, length = 255)
    public String destination;

    @Column(name = "origin_latitude")
    public Double originLatitude;

    @Column(name = "origin_longitude")
    public Double originLongitude;

    @Column(name = "destination_latitude")
    public Double destinationLatitude;

    @Column(name = "destination_longitude")
    public Double destinationLongitude;

    @Column(name = "distance_km", nullable = false)
    public Double distanceKm;

    @Column(name = "estimated_minutes", nullable = false)
    public Integer estimatedMinutes;

    @Column(name = "toll_cost")
    public Double tollCost = 0D;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public RouteStatus status = RouteStatus.ACTIVE;

    @Column(columnDefinition = "TEXT")
    public String waypoints;

    @Column(columnDefinition = "TEXT")
    public String notes;

    public Route() {
    }
}
