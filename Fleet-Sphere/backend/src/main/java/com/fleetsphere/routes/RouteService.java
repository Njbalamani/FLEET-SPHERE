package com.fleetsphere.routes;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.routes.dto.GpsRequest;
import com.fleetsphere.routes.dto.GpsResponse;
import com.fleetsphere.routes.dto.RouteComparisonResponse;
import com.fleetsphere.routes.dto.RouteHistoryResponse;
import com.fleetsphere.routes.dto.RouteRequest;
import com.fleetsphere.routes.dto.RouteResponse;
import com.fleetsphere.routes.dto.SimulationRequest;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RouteService {

    private final RouteRepository repository;
    private final RouteHistoryRepository historyRepository;
    private final GpsPositionRepository gpsRepository;
    private final VehicleRepository vehicleRepository;
    private final TripRepository tripRepository;

    public RouteService(RouteRepository repository, RouteHistoryRepository historyRepository,
                        GpsPositionRepository gpsRepository, VehicleRepository vehicleRepository,
                        TripRepository tripRepository) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.gpsRepository = gpsRepository;
        this.vehicleRepository = vehicleRepository;
        this.tripRepository = tripRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<RouteResponse> list(Pageable pageable, RouteStatus status, String search) {
        Specification<Route> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (search != null && !search.isBlank()) {
                String value = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("routeNumber")), value),
                        cb.like(cb.lower(root.get("name")), value),
                        cb.like(cb.lower(root.get("origin")), value),
                        cb.like(cb.lower(root.get("destination")), value)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(RouteService::toResponse));
    }

    @Transactional(readOnly = true)
    public RouteResponse get(UUID id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Route findEntity(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + id));
    }

    @Audited(action = "ROUTE_CREATED", entityType = "ROUTE")
    public RouteResponse create(RouteRequest request) {
        Route route = new Route();
        apply(route, request);
        route.routeNumber = generateNumber();
        Route saved = repository.save(route);
        recordHistory(saved, "Route created");
        return toResponse(saved);
    }

    @Audited(action = "ROUTE_UPDATED", entityType = "ROUTE")
    public RouteResponse update(UUID id, RouteRequest request) {
        Route route = findEntity(id);
        apply(route, request);
        Route saved = repository.save(route);
        recordHistory(saved, "Route updated");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RouteHistoryResponse> history(UUID routeId) {
        return historyRepository.findByRouteIdOrderByCreatedAtDesc(routeId).stream()
                .map(h -> new RouteHistoryResponse(h.getId(), h.route.getId(), h.distanceKm,
                        h.estimatedMinutes, h.changeDescription, h.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RouteComparisonResponse> compare(List<UUID> routeIds) {
        if (routeIds == null || routeIds.isEmpty()) {
            throw new BusinessException("At least one route id is required");
        }
        return routeIds.stream().map(this::findEntity).map(route -> new RouteComparisonResponse(
                route.getId(), route.routeNumber, route.name, route.distanceKm, route.estimatedMinutes,
                route.tollCost, route.distanceKm == null || route.distanceKm == 0
                ? 0D : Math.round((route.tollCost == null ? 0D : route.tollCost) / route.distanceKm * 100D) / 100D))
                .sorted(Comparator.comparing(RouteComparisonResponse::distanceKm)).toList();
    }

    @Audited(action = "GPS_RECORDED", entityType = "GPS_POSITION")
    public GpsResponse recordGps(GpsRequest request) {
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        GpsPosition position = new GpsPosition();
        position.vehicle = vehicle;
        if (request.tripId() != null) {
            Trip trip = tripRepository.findById(request.tripId())
                    .orElseThrow(() -> new ResourceNotFoundException("Trip not found: " + request.tripId()));
            position.trip = trip;
        }
        if (request.routeId() != null) position.route = findEntity(request.routeId());
        position.latitude = request.latitude();
        position.longitude = request.longitude();
        position.speedKph = request.speedKph();
        position.headingDegrees = request.headingDegrees();
        position.recordedAt = request.recordedAt() == null ? Instant.now() : request.recordedAt();
        position.simulated = false;
        return toResponse(gpsRepository.save(position));
    }

    public GpsResponse simulate(SimulationRequest request) {
        Route route = findEntityForVehicleTrip(request);
        if (route.originLatitude == null || route.originLongitude == null || route.destinationLatitude == null
                || route.destinationLongitude == null) {
            throw new BusinessException("Route does not have map coordinates for simulation");
        }
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        double progress = request.progress();
        double latitude = route.originLatitude + (route.destinationLatitude - route.originLatitude) * progress;
        double longitude = route.originLongitude + (route.destinationLongitude - route.originLongitude) * progress;
        double heading = heading(route.originLatitude, route.originLongitude,
                route.destinationLatitude, route.destinationLongitude);
        GpsPosition position = new GpsPosition();
        position.vehicle = vehicle;
        if (request.tripId() != null) {
            tripRepository.findById(request.tripId()).ifPresent(trip -> position.trip = trip);
        }
        position.route = route;
        position.latitude = latitude;
        position.longitude = longitude;
        position.speedKph = request.speedKph() == null ? 60D : request.speedKph();
        position.headingDegrees = heading;
        position.recordedAt = Instant.now();
        position.simulated = true;
        return toResponse(gpsRepository.save(position));
    }

    @Transactional(readOnly = true)
    public List<GpsResponse> vehiclePositions(UUID vehicleId) {
        return gpsRepository.findTop100ByVehicleIdOrderByRecordedAtDesc(vehicleId).stream()
                .map(RouteService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<GpsResponse> tripPositions(UUID tripId) {
        return gpsRepository.findByTripIdOrderByRecordedAtAsc(tripId).stream()
                .map(RouteService::toResponse).toList();
    }

    private Route findEntityForVehicleTrip(SimulationRequest request) {
        if (request.routeId() != null) {
            return findEntity(request.routeId());
        }
        if (request.tripId() != null) {
            Trip trip = tripRepository.findById(request.tripId())
                    .orElseThrow(() -> new ResourceNotFoundException("Trip not found: " + request.tripId()));
            return repository.findAll().stream()
                    .filter(route -> route.origin.equalsIgnoreCase(trip.pickupLocation)
                            && route.destination.equalsIgnoreCase(trip.destinationLocation))
                    .findFirst()
                    .orElseGet(() -> repository.findAll().stream().findFirst()
                            .orElseThrow(() -> new ResourceNotFoundException("No route available for simulation")));
        }
        return repository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No route available for simulation"));
    }

    private double heading(double lat1, double lon1, double lat2, double lon2) {
        double x = Math.sin(Math.toRadians(lon2 - lon1)) * Math.cos(Math.toRadians(lat2));
        double y = Math.cos(Math.toRadians(lat1)) * Math.sin(Math.toRadians(lat2))
                - Math.sin(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.cos(Math.toRadians(lon2 - lon1));
        return (Math.toDegrees(Math.atan2(x, y)) + 360) % 360;
    }

    private void recordHistory(Route route, String description) {
        RouteHistory history = new RouteHistory();
        history.route = route;
        history.distanceKm = route.distanceKm;
        history.estimatedMinutes = route.estimatedMinutes;
        history.changeDescription = description;
        historyRepository.save(history);
    }

    private String generateNumber() {
        return "RTE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void apply(Route route, RouteRequest request) {
        route.name = request.name();
        route.origin = request.origin();
        route.destination = request.destination();
        route.originLatitude = request.originLatitude();
        route.originLongitude = request.originLongitude();
        route.destinationLatitude = request.destinationLatitude();
        route.destinationLongitude = request.destinationLongitude();
        route.distanceKm = request.distanceKm();
        route.estimatedMinutes = request.estimatedMinutes();
        route.tollCost = request.tollCost() == null ? 0D : request.tollCost();
        route.status = request.status() == null ? RouteStatus.ACTIVE : request.status();
        route.waypoints = request.waypoints();
        route.notes = request.notes();
    }

    public static RouteResponse toResponse(Route route) {
        return new RouteResponse(route.getId(), route.routeNumber, route.name, route.origin, route.destination,
                route.originLatitude, route.originLongitude, route.destinationLatitude, route.destinationLongitude,
                route.distanceKm, route.estimatedMinutes, route.tollCost, route.status, route.waypoints,
                route.getCreatedAt());
    }

    public static GpsResponse toResponse(GpsPosition position) {
        return new GpsResponse(position.getId(), position.vehicle.getId(),
                position.trip == null ? null : position.trip.getId(),
                position.route == null ? null : position.route.getId(),
                position.latitude, position.longitude, position.speedKph, position.headingDegrees,
                position.recordedAt, position.simulated);
    }
}
