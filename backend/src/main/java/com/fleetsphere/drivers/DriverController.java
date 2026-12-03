package com.fleetsphere.drivers;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.drivers.dto.DriverActivityResponse;
import com.fleetsphere.drivers.dto.DriverAssignRequest;
import com.fleetsphere.drivers.dto.DriverRequest;
import com.fleetsphere.drivers.dto.DriverResponse;
import com.fleetsphere.drivers.dto.DriverStatusRequest;
import com.fleetsphere.drivers.dto.DriverVerificationRequest;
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
@RequestMapping("/api/drivers")
@PreAuthorize("isAuthenticated()")
public class DriverController {

    private final DriverService service;

    public DriverController(DriverService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<DriverResponse> list(
            @RequestParam(required = false) DriverStatus status,
            @RequestParam(required = false) VerificationStatus verification,
            @RequestParam(required = false) Boolean available,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return service.list(pageable, status, verification, available, search);
    }

    @GetMapping("/{id}")
    public DriverResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public DriverResponse register(@Valid @RequestBody DriverRequest request) {
        return service.register(request);
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public DriverResponse verify(@PathVariable UUID id, @Valid @RequestBody DriverVerificationRequest request) {
        return service.verify(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public DriverResponse status(@PathVariable UUID id, @Valid @RequestBody DriverStatusRequest request) {
        return service.changeStatus(id, request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER')")
    public Object assign(@PathVariable UUID id, @Valid @RequestBody DriverAssignRequest request,
                         @RequestParam(required = false) Instant startAt) {
        return service.assignVehicle(id, request.vehicleId(), startAt);
    }

    @GetMapping("/{id}/activities")
    public List<DriverActivityResponse> activities(@PathVariable UUID id) {
        return service.activities(id);
    }

    @GetMapping("/{id}/history")
    public List<DriverService.DriverTripHistoryResponse> history(@PathVariable UUID id) {
        return service.history(id);
    }
}
