package com.fleetsphere.expenses;

import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.expenses.dto.ExpenseApprovalRequest;
import com.fleetsphere.expenses.dto.ExpenseRequest;
import com.fleetsphere.expenses.dto.ExpenseResponse;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/expenses")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','FINANCE_OFFICER')")
public class ExpenseController {

    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<ExpenseResponse> list(@RequestParam(required = false) ExpenseStatus status,
                                               @RequestParam(required = false) ExpenseCategory category,
                                               @RequestParam(required = false) UUID vehicleId,
                                               @RequestParam(required = false) Instant from,
                                               @RequestParam(required = false) Instant to,
                                               Pageable pageable) {
        return service.list(pageable, status, category, vehicleId, from, to);
    }

    @PostMapping
    public ExpenseResponse submit(@Valid @RequestBody ExpenseRequest request) {
        return service.submit(request);
    }

    @PatchMapping("/{id}/approval")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_OFFICER','FLEET_MANAGER')")
    public ExpenseResponse approve(@PathVariable UUID id, @Valid @RequestBody ExpenseApprovalRequest request) {
        return service.approve(id, request);
    }
}
