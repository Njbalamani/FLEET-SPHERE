package com.fleetsphere.analytics;

import com.fleetsphere.analytics.dto.DashboardResponse;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.expenses.ExpenseCategory;
import com.fleetsphere.expenses.ExpenseRepository;
import com.fleetsphere.fuel.FuelRecordRepository;
import com.fleetsphere.invoices.InvoiceRepository;
import com.fleetsphere.invoices.InvoiceStatus;
import com.fleetsphere.invoices.PaymentRepository;
import com.fleetsphere.maintenance.MaintenanceRecordRepository;
import com.fleetsphere.shipments.ShipmentRepository;
import com.fleetsphere.shipments.ShipmentStatus;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.trips.TripStatus;
import com.fleetsphere.vehicles.VehicleRepository;
import com.fleetsphere.vehicles.VehicleStatus;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final TripRepository tripRepository;
    private final ShipmentRepository shipmentRepository;
    private final FuelRecordRepository fuelRepository;
    private final MaintenanceRecordRepository maintenanceRepository;
    private final ExpenseRepository expenseRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    public AnalyticsService(VehicleRepository vehicleRepository, DriverRepository driverRepository,
                            TripRepository tripRepository, ShipmentRepository shipmentRepository,
                            FuelRecordRepository fuelRepository, MaintenanceRecordRepository maintenanceRepository,
                            ExpenseRepository expenseRepository, InvoiceRepository invoiceRepository,
                            PaymentRepository paymentRepository) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.tripRepository = tripRepository;
        this.shipmentRepository = shipmentRepository;
        this.fuelRepository = fuelRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.expenseRepository = expenseRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
    }

    @Cacheable(value = "fleet-analytics", key = "#from.toString() + '-' + #to.toString()")
    public DashboardResponse dashboard(Instant from, Instant to) {
        long totalVehicles = vehicleRepository.count();
        long available = vehicleRepository.countByStatus(VehicleStatus.AVAILABLE);
        long inService = vehicleRepository.countByStatus(VehicleStatus.IN_SERVICE);
        long assigned = vehicleRepository.countByStatus(VehicleStatus.ASSIGNED);
        long outOfService = vehicleRepository.countByStatus(VehicleStatus.OUT_OF_SERVICE);
        long inactive = vehicleRepository.countByStatus(VehicleStatus.INACTIVE);
        long activeVehicles = totalVehicles - outOfService - inactive;
        double utilization = totalVehicles == 0 ? 0
                : round((assigned + inService) * 100D / totalVehicles);

        BigDecimal fuelExpense = fuelRepository.sumAmountBetween(from, to);
        BigDecimal maintenanceExpense = maintenanceRepository.sumCostBetween(from, to);
        BigDecimal approvedExpenses = expenseRepository.sumApprovedBetween(from, to);
        BigDecimal revenue = invoiceRepository.sumTotalBetween(
                List.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.PAID, InvoiceStatus.OVERDUE),
                from, to);
        BigDecimal collected = paymentRepository.sumBetween(from, to);
        long ongoing = tripRepository.countByStatusIn(
                List.of(TripStatus.APPROVED, TripStatus.ASSIGNED, TripStatus.IN_PROGRESS));

        return new DashboardResponse(totalVehicles, activeVehicles, available, inService,
                driverRepository.count(), driverRepository.countByAvailableTrue(),
                ongoing, tripRepository.countByStatus(TripStatus.COMPLETED),
                shipmentRepository.count(), shipmentRepository.countByStatus(ShipmentStatus.DELIVERED),
                shipmentRepository.countByStatus(ShipmentStatus.DELAYED),
                nullSafe(fuelExpense), nullSafe(maintenanceExpense), nullSafe(approvedExpenses),
                nullSafe(revenue), nullSafe(collected), utilization,
                round(driverRepository.averagePerformance() == null ? 100D : driverRepository.averagePerformance()),
                monthlyReports(from, to));
    }

    private List<DashboardResponse.MonthlyReport> monthlyReports(Instant from, Instant to) {
        List<DashboardResponse.MonthlyReport> reports = new ArrayList<>();
        YearMonth start = YearMonth.from(from.atZone(ZoneOffset.UTC));
        YearMonth end = YearMonth.from(to.atZone(ZoneOffset.UTC));
        YearMonth cursor = start;
        while (!cursor.isAfter(end)) {
            Instant monthStart = cursor.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            Instant monthEnd = cursor.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            reports.add(new DashboardResponse.MonthlyReport(
                    cursor.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    tripRepository.countByCreatedAtBetween(monthStart, monthEnd),
                    tripRepository.countCompletedBetween(monthStart, monthEnd),
                    shipmentRepository.countByCreatedAtBetween(monthStart, monthEnd),
                    shipmentRepository.countByDeliveredAtBetween(monthStart, monthEnd),
                    nullSafe(fuelRepository.sumAmountBetween(monthStart, monthEnd)),
                    nullSafe(maintenanceRepository.sumCostBetween(monthStart, monthEnd)),
                    nullSafe(invoiceRepository.sumTotalBetween(
                            List.of(InvoiceStatus.ISSUED, InvoiceStatus.PARTIALLY_PAID,
                                    InvoiceStatus.PAID, InvoiceStatus.OVERDUE), monthStart, monthEnd))));
            cursor = cursor.plusMonths(1);
        }
        return reports;
    }

    private static BigDecimal nullSafe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static double round(double value) {
        return Math.round(value * 100D) / 100D;
    }
}
