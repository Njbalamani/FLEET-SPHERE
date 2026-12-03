package com.fleetsphere.trips;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.trips.dto.TripAssignRequest;
import com.fleetsphere.trips.dto.TripCancelRequest;
import com.fleetsphere.trips.dto.TripCompleteRequest;
import com.fleetsphere.trips.dto.TripRequest;
import com.fleetsphere.trips.dto.TripResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trips")
@PreAuthorize("isAuthenticated()")
public class TripController {

    private final TripService service;

    public TripController(TripService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<TripResponse> list(
            @RequestParam(required = false) TripStatus status,
            @RequestParam(required = false) UUID driverId,
            @RequestParam(required = false) UUID vehicleId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            Pageable pageable) {
        return service.list(pageable, status, driverId, vehicleId, from, to);
    }

    @GetMapping("/{id}")
    public TripResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    public TripResponse create(@Valid @RequestBody TripRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public TripResponse approve(@PathVariable UUID id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public TripResponse assign(@PathVariable UUID id, @Valid @RequestBody TripAssignRequest request) {
        return service.assign(id, request);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','DRIVER')")
    public TripResponse start(@PathVariable UUID id) {
        return service.start(id);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','DRIVER')")
    public TripResponse complete(@PathVariable UUID id, @RequestBody(required = false) TripCompleteRequest request) {
        return service.complete(id, request == null ? new TripCompleteRequest(null, null) : request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public TripResponse cancel(@PathVariable UUID id, @Valid @RequestBody TripCancelRequest request) {
        return service.cancel(id, request);
    }

    @GetMapping("/history")
    public List<TripResponse> history(@RequestParam(required = false) UUID driverId,
                                      @RequestParam(required = false) UUID vehicleId) {
        return service.history(driverId, vehicleId);
    }
}
