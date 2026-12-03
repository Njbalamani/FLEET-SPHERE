package com.fleetsphere.compliance;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/compliance")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FLEET_MANAGER','OPERATIONS_MANAGER','MAINTENANCE_ENGINEER','FINANCE_OFFICER')")
public class ComplianceController {

    private final ComplianceService complianceService;

    public ComplianceController(ComplianceService complianceService) {
        this.complianceService = complianceService;
    }

    @GetMapping("/expiring")
    public List<ComplianceService.ComplianceItem> expiring(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "100") int limit) {
        return complianceService.expiring(days, limit);
    }
}
