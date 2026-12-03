package com.fleetsphere.maintenance;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.maintenance.dto.AssignRequest;
import com.fleetsphere.maintenance.dto.CompleteRepairRequest;
import com.fleetsphere.maintenance.dto.MaintenanceResponse;
import com.fleetsphere.maintenance.dto.PartUsageRequest;
import com.fleetsphere.maintenance.dto.RepairRequestDto;
import com.fleetsphere.maintenance.dto.RepairResponse;
import com.fleetsphere.maintenance.dto.ScheduleRequest;
import com.fleetsphere.maintenance.dto.ScheduleResponse;
import com.fleetsphere.maintenance.dto.SparePartRequest;
import com.fleetsphere.maintenance.dto.SparePartResponse;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.roles.Roles;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import com.fleetsphere.vehicles.VehicleService;
import com.fleetsphere.vehicles.VehicleStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class MaintenanceService {

    private final MaintenanceScheduleRepository scheduleRepository;
    private final RepairRequestRepository repairRepository;
    private final MaintenanceRecordRepository recordRepository;
    private final SparePartRepository sparePartRepository;
    private final MaintenancePartRepository partRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher events;

    public MaintenanceService(MaintenanceScheduleRepository scheduleRepository,
                              RepairRequestRepository repairRepository,
                              MaintenanceRecordRepository recordRepository,
                              SparePartRepository sparePartRepository,
                              MaintenancePartRepository partRepository,
                              VehicleRepository vehicleRepository,
                              VehicleService vehicleService,
                              UserRepository userRepository,
                              NotificationService notificationService,
                              ApplicationEventPublisher events) {
        this.scheduleRepository = scheduleRepository;
        this.repairRepository = repairRepository;
        this.recordRepository = recordRepository;
        this.sparePartRepository = sparePartRepository;
        this.partRepository = partRepository;
        this.vehicleRepository = vehicleRepository;
        this.vehicleService = vehicleService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ScheduleResponse> schedules(Pageable pageable, UUID vehicleId, MaintenanceStatus status) {
        Specification<MaintenanceSchedule> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vehicleId != null) predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(scheduleRepository.findAll(spec, pageable).map(MaintenanceService::toResponse));
    }

    @Audited(action = "MAINTENANCE_SCHEDULE_CREATED", entityType = "MAINTENANCE_SCHEDULE")
    public ScheduleResponse createSchedule(ScheduleRequest request) {
        Vehicle vehicle = vehicle(request.vehicleId());
        MaintenanceSchedule schedule = new MaintenanceSchedule();
        schedule.vehicle = vehicle;
        schedule.serviceType = request.serviceType();
        schedule.dueDate = request.dueDate();
        schedule.dueOdometerKm = request.dueOdometerKm();
        schedule.notes = request.notes();
        return toResponse(scheduleRepository.save(schedule));
    }

    @Transactional(readOnly = true)
    public PagedResponse<RepairResponse> repairs(Pageable pageable, UUID vehicleId, MaintenanceStatus status,
                                                 RepairPriority priority) {
        Specification<RepairRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vehicleId != null) predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (priority != null) predicates.add(cb.equal(root.get("priority"), priority));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repairRepository.findAll(spec, pageable).map(MaintenanceService::toResponse));
    }

    @Audited(action = "REPAIR_REQUESTED", entityType = "REPAIR_REQUEST")
    public RepairResponse requestRepair(RepairRequestDto request) {
        RepairRequest repair = new RepairRequest();
        repair.vehicle = vehicle(request.vehicleId());
        repair.description = request.description();
        repair.priority = request.priority() == null ? RepairPriority.MEDIUM : request.priority();
        repair.requestedAt = Instant.now();
        repair.requestedBy = currentUser();
        RepairRequest saved = repairRepository.save(repair);
        vehicleService.setStatus(repair.vehicle.getId(), VehicleStatus.IN_SERVICE);
        notificationService.createForRoles(Roles.MAINTENANCE, "REPAIR_REQUESTED", "Repair requested",
                repair.vehicle.registrationNumber + ": " + repair.description,
                repair.priority == RepairPriority.CRITICAL
                        ? Notification.Severity.CRITICAL : Notification.Severity.WARNING, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "REPAIR_ASSIGNED", entityType = "REPAIR_REQUEST")
    public RepairResponse assignRepair(UUID repairId, AssignRequest request) {
        RepairRequest repair = repair(repairId);
        User engineer = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.userId()));
        if (engineer.role != com.fleetsphere.users.Role.MAINTENANCE_ENGINEER
                && engineer.role != com.fleetsphere.users.Role.SUPER_ADMIN) {
            throw new BusinessException("Assigned user must be a maintenance engineer");
        }
        repair.assignedTo = engineer;
        repair.status = MaintenanceStatus.IN_PROGRESS;
        RepairRequest saved = repairRepository.save(repair);
        notificationService.createForUser(engineer.getId(), "REPAIR_ASSIGNED", "Repair assigned",
                "You are assigned to repair " + repair.vehicle.registrationNumber,
                Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "MAINTENANCE_COMPLETED", entityType = "MAINTENANCE_RECORD")
    public MaintenanceResponse completeRepair(CompleteRepairRequest request) {
        RepairRequest repair = repair(request.repairRequestId());
        if (repair.status == MaintenanceStatus.COMPLETED) {
            throw new BusinessException("Repair request is already completed");
        }
        double partsCost = 0D;
        if (request.parts() != null) {
            for (PartUsageRequest usage : request.parts()) {
                SparePart part = sparePartRepository.findById(usage.sparePartId())
                        .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));
                if (part.quantityInStock < usage.quantity()) {
                    throw new BusinessException("Insufficient stock for part: " + part.name);
                }
                part.quantityInStock -= usage.quantity();
                sparePartRepository.save(part);
                partsCost += part.unitCost * usage.quantity();
            }
        }
        MaintenanceRecord record = new MaintenanceRecord();
        record.vehicle = repair.vehicle;
        record.repairRequest = repair;
        record.completedBy = currentUser();
        record.serviceType = request.serviceType();
        record.description = request.description();
        record.cost = request.cost() + partsCost;
        record.serviceDate = request.serviceDate() == null ? Instant.now() : request.serviceDate();
        record.odometerKm = request.odometerKm();
        record.vendor = request.vendor();
        record.downtimeMinutes = request.downtimeMinutes() == null ? 0 : request.downtimeMinutes();
        MaintenanceRecord saved = recordRepository.save(record);
        for (PartUsageRequest usage : request.parts() == null ? List.<PartUsageRequest>of() : request.parts()) {
            MaintenancePart link = new MaintenancePart();
            SparePart part = sparePartRepository.findById(usage.sparePartId()).orElseThrow();
            link.maintenanceRecord = saved;
            link.sparePart = part;
            link.quantity = usage.quantity();
            link.unitCost = part.unitCost;
            partRepository.save(link);
        }
        repair.status = MaintenanceStatus.COMPLETED;
        repair.resolvedAt = Instant.now();
        repairRepository.save(repair);
        scheduleRepository.findByStatusAndDueDateBefore(MaintenanceStatus.PENDING, Instant.now())
                .stream().filter(s -> s.vehicle.getId().equals(repair.vehicle.getId()))
                .forEach(s -> s.status = MaintenanceStatus.COMPLETED);
        vehicleService.updateOdometer(repair.vehicle.getId(), record.odometerKm);
        vehicleService.setStatus(repair.vehicle.getId(), VehicleStatus.AVAILABLE);
        notificationService.createForRoles(Roles.FINANCE, "MAINTENANCE_EXPENSE", "Maintenance expense recorded",
                repair.vehicle.registrationNumber + " - " + record.cost,
                Notification.Severity.INFO, saved.getId());
        events.publishEvent(new MaintenanceCompletedEvent(saved.getId(), repair.vehicle.getId(),
                BigDecimal.valueOf(record.cost), record.serviceDate, "MAINT-" + saved.getId()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MaintenanceResponse> records(Pageable pageable, UUID vehicleId) {
        Specification<MaintenanceRecord> spec = (root, query, cb) -> vehicleId == null
                ? cb.conjunction() : cb.equal(root.get("vehicle").get("id"), vehicleId);
        return PagedResponse.from(recordRepository.findAll(spec, pageable).map(MaintenanceService::toResponse));
    }

    @Transactional(readOnly = true)
    public List<SparePartResponse> parts() {
        return sparePartRepository.findAll().stream().map(MaintenanceService::toResponse).toList();
    }

    public SparePartResponse createPart(SparePartRequest request) {
        if (sparePartRepository.findBySkuIgnoreCase(request.sku()).isPresent()) {
            throw new BusinessException("SKU already exists");
        }
        SparePart part = new SparePart();
        part.sku = request.sku().toUpperCase();
        part.name = request.name();
        part.quantityInStock = request.quantityInStock();
        part.unitCost = request.unitCost();
        part.reorderLevel = request.reorderLevel();
        return toResponse(sparePartRepository.save(part));
    }

    @Scheduled(fixedDelayString = "PT30M")
    public void notifyDueSchedules() {
        for (MaintenanceSchedule schedule : scheduleRepository.findByStatusAndDueDateBefore(
                MaintenanceStatus.PENDING, Instant.now().plus(java.time.Duration.ofDays(7)))) {
            notificationService.createForRoles(Roles.MAINTENANCE, "MAINTENANCE_DUE", "Maintenance due",
                    schedule.vehicle.registrationNumber + " due " + schedule.dueDate,
                    Notification.Severity.WARNING, schedule.getId());
        }
    }

    private Vehicle vehicle(UUID id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));
    }

    private RepairRequest repair(UUID id) {
        return repairRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repair request not found: " + id));
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    public static ScheduleResponse toResponse(MaintenanceSchedule schedule) {
        return new ScheduleResponse(schedule.getId(), schedule.vehicle.getId(), schedule.vehicle.registrationNumber,
                schedule.serviceType, schedule.dueDate, schedule.dueOdometerKm, schedule.status,
                schedule.notes, schedule.getCreatedAt());
    }

    public static RepairResponse toResponse(RepairRequest repair) {
        return new RepairResponse(repair.getId(), repair.vehicle.getId(), repair.vehicle.registrationNumber,
                repair.description, repair.priority, repair.status,
                repair.assignedTo == null ? null : repair.assignedTo.getId(),
                repair.assignedTo == null ? null : repair.assignedTo.fullName,
                repair.requestedAt, repair.resolvedAt);
    }

    public static MaintenanceResponse toResponse(MaintenanceRecord record) {
        return new MaintenanceResponse(record.getId(), record.vehicle.getId(), record.vehicle.registrationNumber,
                record.repairRequest == null ? null : record.repairRequest.getId(), record.serviceType,
                record.serviceDate, record.description, record.cost, record.odometerKm, record.vendor,
                record.downtimeMinutes, record.completedBy == null ? null : record.completedBy.getId(),
                record.getCreatedAt());
    }

    public static SparePartResponse toResponse(SparePart part) {
        return new SparePartResponse(part.getId(), part.sku, part.name, part.quantityInStock,
                part.unitCost, part.reorderLevel);
    }
}
