package com.fleetsphere.shipments;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.shipments.dto.DeliveryConfirmRequest;
import com.fleetsphere.shipments.dto.ShipmentAssignRequest;
import com.fleetsphere.shipments.dto.ShipmentRequest;
import com.fleetsphere.shipments.dto.ShipmentResponse;
import com.fleetsphere.shipments.dto.ShipmentStatusRequest;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/shipments")
@PreAuthorize("isAuthenticated()")
public class ShipmentController {

    private final ShipmentService service;

    public ShipmentController(ShipmentService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<ShipmentResponse> list(@RequestParam(required = false) ShipmentStatus status,
                                                @RequestParam(required = false) UUID tripId,
                                                @RequestParam(required = false) String search,
                                                Pageable pageable) {
        return service.list(pageable, status, tripId, search);
    }

    @GetMapping("/{id}")
    public ShipmentResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/track/{trackingNumber}")
    public ShipmentResponse track(@PathVariable String trackingNumber) {
        return service.track(trackingNumber);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public ShipmentResponse register(@Valid @RequestBody ShipmentRequest request) {
        return service.register(request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public ShipmentResponse assign(@PathVariable UUID id, @Valid @RequestBody ShipmentAssignRequest request) {
        return service.assign(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','DRIVER')")
    public ShipmentResponse status(@PathVariable UUID id, @Valid @RequestBody ShipmentStatusRequest request) {
        return service.updateStatus(id, request);
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','DRIVER')")
    public ShipmentResponse deliver(@PathVariable UUID id, @Valid @RequestBody DeliveryConfirmRequest request) {
        return service.confirmDelivery(id, request);
    }
}
