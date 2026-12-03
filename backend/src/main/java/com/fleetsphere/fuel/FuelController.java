package com.fleetsphere.fuel;

import com.fleetsphere.common.ApiResponse;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.fuel.dto.FuelAlertResponse;
import com.fleetsphere.fuel.dto.FuelEfficiencyResponse;
import com.fleetsphere.fuel.dto.FuelRequest;
import com.fleetsphere.fuel.dto.FuelResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/fuel")
@PreAuthorize("isAuthenticated()")
public class FuelController {

    private final FuelService service;

    public FuelController(FuelService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<FuelResponse> list(@RequestParam(required = false) UUID vehicleId,
                                            @RequestParam(required = false) Instant from,
                                            @RequestParam(required = false) Instant to,
                                            Pageable pageable) {
        return service.list(pageable, vehicleId, from, to);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','FINANCE_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public FuelResponse record(@Valid @RequestBody FuelRequest request) {
        return service.record(request);
    }

    @GetMapping("/efficiency")
    public List<FuelEfficiencyResponse> efficiency(@RequestParam(required = false) UUID vehicleId) {
        return service.efficiency(vehicleId);
    }

    @GetMapping("/alerts")
    public List<FuelAlertResponse> alerts() {
        return service.alerts();
    }

    @PatchMapping("/alerts/{id}/acknowledge")
    public ApiResponse<String> acknowledge(@PathVariable UUID id) {
        service.acknowledgeAlert(id);
        return ApiResponse.ok("Alert acknowledged");
    }
}
