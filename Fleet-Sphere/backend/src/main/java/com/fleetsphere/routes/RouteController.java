package com.fleetsphere.routes;

import com.fleetsphere.common.ApiResponse;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.routes.dto.GpsRequest;
import com.fleetsphere.routes.dto.GpsResponse;
import com.fleetsphere.routes.dto.RouteComparisonResponse;
import com.fleetsphere.routes.dto.RouteHistoryResponse;
import com.fleetsphere.routes.dto.RouteRequest;
import com.fleetsphere.routes.dto.RouteResponse;
import com.fleetsphere.routes.dto.SimulationRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/routes")
@PreAuthorize("isAuthenticated()")
public class RouteController {

    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<RouteResponse> list(@RequestParam(required = false) RouteStatus status,
                                             @RequestParam(required = false) String search,
                                             Pageable pageable) {
        return service.list(pageable, status, search);
    }

    @GetMapping("/{id}")
    public RouteResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public RouteResponse create(@Valid @RequestBody RouteRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public RouteResponse update(@PathVariable UUID id, @Valid @RequestBody RouteRequest request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/history")
    public List<RouteHistoryResponse> history(@PathVariable UUID id) {
        return service.history(id);
    }

    @GetMapping("/compare")
    public List<RouteComparisonResponse> compare(@RequestParam List<UUID> ids) {
        return service.compare(ids);
    }

    @PostMapping("/gps")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','DRIVER')")
    public GpsResponse recordGps(@Valid @RequestBody GpsRequest request) {
        return service.recordGps(request);
    }

    @PostMapping("/simulate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public GpsResponse simulate(@Valid @RequestBody SimulationRequest request) {
        return service.simulate(request);
    }

    @GetMapping("/gps/vehicle/{vehicleId}")
    public List<GpsResponse> vehiclePositions(@PathVariable UUID vehicleId) {
        return service.vehiclePositions(vehicleId);
    }

    @GetMapping("/gps/trip/{tripId}")
    public List<GpsResponse> tripPositions(@PathVariable UUID tripId) {
        return service.tripPositions(tripId);
    }
}
