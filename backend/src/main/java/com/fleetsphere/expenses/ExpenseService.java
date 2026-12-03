package com.fleetsphere.expenses;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.expenses.dto.ExpenseApprovalRequest;
import com.fleetsphere.expenses.dto.ExpenseRequest;
import com.fleetsphere.expenses.dto.ExpenseResponse;
import com.fleetsphere.fuel.FuelPurchasedEvent;
import com.fleetsphere.maintenance.MaintenanceCompletedEvent;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.roles.Roles;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.vehicles.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ExpenseService {

    private final ExpenseRepository repository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final TripRepository tripRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;

    public ExpenseService(ExpenseRepository repository, UserRepository userRepository,
                          VehicleRepository vehicleRepository, TripRepository tripRepository,
                          DriverRepository driverRepository, NotificationService notificationService) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.tripRepository = tripRepository;
        this.driverRepository = driverRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ExpenseResponse> list(Pageable pageable, ExpenseStatus status, ExpenseCategory category,
                                               UUID vehicleId, Instant from, Instant to) {
        Specification<Expense> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (category != null) predicates.add(cb.equal(root.get("category"), category));
            if (vehicleId != null) predicates.add(cb.equal(root.get("vehicle").get("id"), vehicleId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("expenseDate"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("expenseDate"), to));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(repository.findAll(spec, pageable).map(ExpenseService::toResponse));
    }

    @Audited(action = "EXPENSE_SUBMITTED", entityType = "EXPENSE")
    public ExpenseResponse submit(ExpenseRequest request) {
        Expense expense = new Expense();
        expense.category = request.category();
        expense.amount = request.amount();
        expense.expenseDate = request.expenseDate() == null ? Instant.now() : request.expenseDate();
        expense.description = request.description();
        expense.receiptPath = request.receiptPath();
        if (request.vehicleId() != null) expense.vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        if (request.tripId() != null) expense.trip = tripRepository.findById(request.tripId())
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found"));
        if (request.driverId() != null) expense.driver = driverRepository.findById(request.driverId())
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found"));
        expense.submittedBy = currentUser();
        expense.status = ExpenseStatus.PENDING;
        Expense saved = repository.save(expense);
        notificationService.createForRoles(Roles.FINANCE, "EXPENSE_SUBMITTED", "Expense pending approval",
                saved.description + " - " + saved.amount, Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "EXPENSE_APPROVED", entityType = "EXPENSE")
    public ExpenseResponse approve(UUID id, ExpenseApprovalRequest request) {
        Expense expense = find(id);
        if (expense.status != ExpenseStatus.PENDING) {
            throw new BusinessException("Only pending expenses can be reviewed");
        }
        User actor = currentUser();
        if (actor != null && expense.submittedBy != null && actor.getId().equals(expense.submittedBy.getId())) {
            throw new BusinessException("You cannot approve or reject your own expense", HttpStatus.FORBIDDEN);
        }
        expense.status = Boolean.TRUE.equals(request.approved()) ? ExpenseStatus.APPROVED : ExpenseStatus.REJECTED;
        expense.approvedBy = actor;
        expense.approvedAt = Instant.now();
        expense.rejectionReason = Boolean.TRUE.equals(request.approved()) ? null : request.reason();
        Expense saved = repository.save(expense);
        if (expense.submittedBy != null) {
            notificationService.createForUser(expense.submittedBy.getId(), "EXPENSE_REVIEWED",
                    "Expense " + expense.status.name().toLowerCase(),
                    expense.description + " was " + expense.status.name().toLowerCase(),
                    expense.status == ExpenseStatus.APPROVED
                            ? Notification.Severity.INFO : Notification.Severity.WARNING, saved.getId());
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalApproved(Instant from, Instant to) {
        return repository.sumApprovedBetween(from, to);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalApprovedByCategory(ExpenseCategory category, Instant from, Instant to) {
        return repository.sumApprovedByCategoryBetween(category, from, to);
    }

    @EventListener
    public void onFuelPurchased(FuelPurchasedEvent event) {
        if (repository.existsBySourceTypeAndSourceId("FUEL", event.fuelRecordId().toString())) return;
        Expense expense = new Expense();
        expense.category = ExpenseCategory.FUEL;
        expense.amount = event.amount();
        expense.expenseDate = event.purchaseDate();
        expense.description = "Fuel purchase " + (event.reference() == null ? "" : event.reference());
        expense.sourceType = "FUEL";
        expense.sourceId = event.fuelRecordId().toString();
        expense.status = ExpenseStatus.PENDING;
        vehicleRepository.findById(event.vehicleId()).ifPresent(vehicle -> expense.vehicle = vehicle);
        if (event.tripId() != null) tripRepository.findById(event.tripId()).ifPresent(trip -> expense.trip = trip);
        repository.save(expense);
    }

    @EventListener
    public void onMaintenanceCompleted(MaintenanceCompletedEvent event) {
        if (repository.existsBySourceTypeAndSourceId("MAINTENANCE", event.maintenanceRecordId().toString())) return;
        Expense expense = new Expense();
        expense.category = ExpenseCategory.MAINTENANCE;
        expense.amount = event.amount();
        expense.expenseDate = event.serviceDate();
        expense.description = "Maintenance service " + event.reference();
        expense.sourceType = "MAINTENANCE";
        expense.sourceId = event.maintenanceRecordId().toString();
        expense.status = ExpenseStatus.PENDING;
        vehicleRepository.findById(event.vehicleId()).ifPresent(vehicle -> expense.vehicle = vehicle);
        repository.save(expense);
    }

    private Expense find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found: " + id));
    }

    private User currentUser() {
        String email = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    public static ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.category, expense.amount, expense.expenseDate,
                expense.description, expense.vehicle == null ? null : expense.vehicle.getId(),
                expense.trip == null ? null : expense.trip.getId(),
                expense.driver == null ? null : expense.driver.getId(),
                expense.submittedBy == null ? null : expense.submittedBy.getId(),
                expense.status, expense.approvedBy == null ? null : expense.approvedBy.getId(),
                expense.approvedAt, expense.rejectionReason, expense.getCreatedAt());
    }
}
