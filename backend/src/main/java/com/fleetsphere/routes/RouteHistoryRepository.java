package com.fleetsphere.routes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RouteHistoryRepository extends JpaRepository<RouteHistory, UUID> {

    List<RouteHistory> findByRouteIdOrderByCreatedAtDesc(UUID routeId);
}
