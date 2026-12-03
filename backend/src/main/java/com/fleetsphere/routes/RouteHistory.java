package com.fleetsphere.routes;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "route_history", indexes = {
        @Index(name = "idx_route_history_route", columnList = "route_id")
})
public class RouteHistory extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    public Route route;

    @Column(name = "distance_km", nullable = false)
    public Double distanceKm;

    @Column(name = "estimated_minutes", nullable = false)
    public Integer estimatedMinutes;

    @Column(columnDefinition = "TEXT")
    public String changeDescription;

    public RouteHistory() {
    }
}
