package com.fleetsphere.maintenance;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.maintenance.dto.AssignRequest;
import com.fleetsphere.maintenance.dto.CompleteRepairRequest;
import com.fleetsphere.maintenance.dto.MaintenanceResponse;
import com.fleetsphere.maintenance.dto.RepairRequestDto;
import com.fleetsphere.maintenance.dto.RepairResponse;
import com.fleetsphere.maintenance.dto.ScheduleRequest;
import com.fleetsphere.maintenance.dto.ScheduleResponse;
import com.fleetsphere.maintenance.dto.SparePartRequest;
import com.fleetsphere.maintenance.dto.SparePartResponse;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/maintenance")
@PreAuthorize("isAuthenticated()")
public class MaintenanceController {

    private final MaintenanceService service;

    public MaintenanceController(MaintenanceService service) {
        this.service = service;
    }

    @GetMapping("/schedules")
    public PagedResponse<ScheduleResponse> schedules(@RequestParam(required = false) UUID vehicleId,
                                                     @RequestParam(required = false) MaintenanceStatus status,
                                                     Pageable pageable) {
        return service.schedules(pageable, vehicleId, status);
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','MAINTENANCE_ENGINEER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse createSchedule(@Valid @RequestBody ScheduleRequest request) {
        return service.createSchedule(request);
    }

    @GetMapping("/repairs")
    public PagedResponse<RepairResponse> repairs(@RequestParam(required = false) UUID vehicleId,
                                                 @RequestParam(required = false) MaintenanceStatus status,
                                                 @RequestParam(required = false) RepairPriority priority,
                                                 Pageable pageable) {
        return service.repairs(pageable, vehicleId, status, priority);
    }

    @PostMapping("/repairs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','MAINTENANCE_ENGINEER')")
    public RepairResponse requestRepair(@Valid @RequestBody RepairRequestDto request) {
        return service.requestRepair(request);
    }

    @PostMapping("/repairs/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','MAINTENANCE_ENGINEER')")
    public RepairResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignRequest request) {
        return service.assignRepair(id, request);
    }

    @PostMapping("/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','MAINTENANCE_ENGINEER')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceResponse complete(@Valid @RequestBody CompleteRepairRequest request) {
        return service.completeRepair(request);
    }

    @GetMapping("/records")
    public PagedResponse<MaintenanceResponse> records(@RequestParam(required = false) UUID vehicleId,
                                                      Pageable pageable) {
        return service.records(pageable, vehicleId);
    }

    @GetMapping("/parts")
    public List<SparePartResponse> parts() {
        return service.parts();
    }

    @PostMapping("/parts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','MAINTENANCE_ENGINEER')")
    public SparePartResponse createPart(@Valid @RequestBody SparePartRequest request) {
        return service.createPart(request);
    }
}
