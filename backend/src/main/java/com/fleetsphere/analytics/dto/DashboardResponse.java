package com.fleetsphere.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        long totalVehicles,
        long activeVehicles,
        long availableVehicles,
        long inServiceVehicles,
        long totalDrivers,
        long availableDrivers,
        long ongoingTrips,
        long completedTrips,
        long totalShipments,
        long deliveredShipments,
        long delayedShipments,
        BigDecimal fuelExpense,
        BigDecimal maintenanceExpense,
        BigDecimal approvedExpenseTotal,
        BigDecimal invoicedRevenue,
        BigDecimal collectedPayments,
        double fleetUtilizationPercent,
        double averageDriverPerformance,
        List<MonthlyReport> monthlyReports
) {
    public record MonthlyReport(String month, long tripsCreated, long tripsCompleted, long shipments,
                                long deliveries, BigDecimal fuelExpense, BigDecimal maintenanceExpense,
                                BigDecimal revenue) {
    }
}
