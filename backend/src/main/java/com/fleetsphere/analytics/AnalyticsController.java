package com.fleetsphere.analytics;

import com.fleetsphere.analytics.dto.DashboardResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("isAuthenticated()")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@RequestParam(required = false) Instant from,
                                       @RequestParam(required = false) Instant to) {
        Instant end = to == null ? Instant.now().truncatedTo(ChronoUnit.MINUTES) : to;
        Instant start = from == null ? YearMonth.from(end.atZone(ZoneOffset.UTC)).minusMonths(11)
                .atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC) : from;
        return service.dashboard(start, end);
    }

    @GetMapping("/monthly")
    public List<DashboardResponse.MonthlyReport> monthly(@RequestParam(required = false) Instant from,
                                                         @RequestParam(required = false) Instant to) {
        Instant end = to == null ? Instant.now().truncatedTo(ChronoUnit.MINUTES) : to;
        Instant start = from == null ? YearMonth.from(end.atZone(ZoneOffset.UTC)).minusMonths(11)
                .atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC) : from;
        return service.dashboard(start, end).monthlyReports();
    }
}
