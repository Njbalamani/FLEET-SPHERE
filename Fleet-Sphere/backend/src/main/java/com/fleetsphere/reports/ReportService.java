package com.fleetsphere.reports;

import com.fleetsphere.common.BusinessException;
import com.fleetsphere.drivers.Driver;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.expenses.Expense;
import com.fleetsphere.expenses.ExpenseRepository;
import com.fleetsphere.fuel.FuelRecord;
import com.fleetsphere.fuel.FuelRecordRepository;
import com.fleetsphere.invoices.Invoice;
import com.fleetsphere.invoices.InvoiceRepository;
import com.fleetsphere.maintenance.MaintenanceRecord;
import com.fleetsphere.maintenance.MaintenanceRecordRepository;
import com.fleetsphere.shipments.Shipment;
import com.fleetsphere.shipments.ShipmentRepository;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final TripRepository tripRepository;
    private final ShipmentRepository shipmentRepository;
    private final ExpenseRepository expenseRepository;
    private final FuelRecordRepository fuelRecordRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final InvoiceRepository invoiceRepository;

    public ReportService(VehicleRepository vehicleRepository, DriverRepository driverRepository,
                         TripRepository tripRepository, ShipmentRepository shipmentRepository,
                         ExpenseRepository expenseRepository, FuelRecordRepository fuelRecordRepository,
                         MaintenanceRecordRepository maintenanceRecordRepository, InvoiceRepository invoiceRepository) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.tripRepository = tripRepository;
        this.shipmentRepository = shipmentRepository;
        this.expenseRepository = expenseRepository;
        this.fuelRecordRepository = fuelRecordRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public CsvReport export(String dataset) {
        return switch (dataset.toLowerCase()) {
            case "vehicles" -> vehicles();
            case "drivers" -> drivers();
            case "trips" -> trips();
            case "shipments" -> shipments();
            case "expenses" -> expenses();
            case "fuel" -> fuel();
            case "maintenance" -> maintenance();
            case "invoices" -> invoices();
            default -> throw new BusinessException("Unknown report dataset: " + dataset);
        };
    }

    private CsvReport vehicles() {
        List<List<String>> rows = new ArrayList<>();
        for (Vehicle vehicle : vehicleRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(vehicle.vin, vehicle.registrationNumber, vehicle.make, vehicle.model,
                    vehicle.modelYear, vehicle.category, vehicle.status, vehicle.odometerKm,
                    vehicle.registrationExpiry, vehicle.insuranceProvider, vehicle.insurancePolicyNumber,
                    vehicle.insuranceExpiry));
        }
        return report("vehicles", List.of("VIN", "Registration", "Make", "Model", "Year", "Category",
                "Status", "Odometer km", "Registration expiry", "Insurance provider", "Insurance policy",
                "Insurance expiry"), rows);
    }

    private CsvReport drivers() {
        List<List<String>> rows = new ArrayList<>();
        for (Driver driver : driverRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(driver.user == null ? null : driver.user.fullName,
                    driver.user == null ? null : driver.user.email, driver.licenseNumber,
                    driver.licenseIssuer, driver.licenseExpiry, driver.verificationStatus, driver.status,
                    driver.available, driver.performanceScore, driver.totalTrips, driver.onTimeDeliveries,
                    driver.hireDate));
        }
        return report("drivers", List.of("Driver", "Email", "License number", "License issuer",
                "License expiry", "Verification", "Status", "Available", "Performance score",
                "Total trips", "On-time deliveries", "Hire date"), rows);
    }

    private CsvReport trips() {
        List<List<String>> rows = new ArrayList<>();
        for (Trip trip : tripRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(trip.tripNumber, trip.title,
                    trip.requestedBy == null ? null : trip.requestedBy.fullName,
                    trip.vehicle == null ? null : trip.vehicle.registrationNumber,
                    trip.driver == null || trip.driver.user == null ? null : trip.driver.user.fullName,
                    trip.pickupLocation, trip.destinationLocation, trip.scheduledDeparture,
                    trip.scheduledArrival, trip.actualDeparture, trip.actualArrival, trip.distanceKm,
                    trip.status, trip.cargoDescription, trip.cancellationReason, trip.completionNotes));
        }
        return report("trips", List.of("Trip number", "Title", "Requested by", "Vehicle", "Driver",
                "Pickup", "Destination", "Scheduled departure", "Scheduled arrival", "Actual departure",
                "Actual arrival", "Distance km", "Status", "Cargo", "Cancellation reason",
                "Completion notes"), rows);
    }

    private CsvReport shipments() {
        List<List<String>> rows = new ArrayList<>();
        for (Shipment shipment : shipmentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(shipment.trackingNumber,
                    shipment.customer == null ? null : shipment.customer.name,
                    shipment.trip == null ? null : shipment.trip.tripNumber, shipment.origin,
                    shipment.destination, shipment.weightKg, shipment.scheduledDelivery,
                    shipment.deliveredAt, shipment.status, shipment.recipientName,
                    shipment.deliveryConfirmation, shipment.deliveryNotes));
        }
        return report("shipments", List.of("Tracking number", "Customer", "Trip number", "Origin",
                "Destination", "Weight kg", "Scheduled delivery", "Delivered at", "Status",
                "Recipient", "Confirmation", "Delivery notes"), rows);
    }

    private CsvReport expenses() {
        List<List<String>> rows = new ArrayList<>();
        for (Expense expense : expenseRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(expense.category, expense.amount, expense.expenseDate, expense.description,
                    expense.vehicle == null ? null : expense.vehicle.registrationNumber,
                    expense.trip == null ? null : expense.trip.tripNumber, expense.status,
                    expense.submittedBy == null ? null : expense.submittedBy.fullName,
                    expense.approvedBy == null ? null : expense.approvedBy.fullName,
                    expense.approvedAt, expense.rejectionReason, expense.receiptPath,
                    expense.sourceType, expense.sourceId));
        }
        return report("expenses", List.of("Category", "Amount", "Expense date", "Description", "Vehicle",
                "Trip number", "Status", "Submitted by", "Approved by", "Approved at",
                "Rejection reason", "Receipt path", "Source type", "Source id"), rows);
    }

    private CsvReport fuel() {
        List<List<String>> rows = new ArrayList<>();
        for (FuelRecord record : fuelRecordRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(record.vehicle == null ? null : record.vehicle.registrationNumber,
                    record.trip == null ? null : record.trip.tripNumber, record.purchaseDate,
                    record.liters, record.pricePerLiter, record.amount, record.odometerKm,
                    record.station, record.paymentReference, record.notes));
        }
        return report("fuel", List.of("Vehicle", "Trip number", "Purchase date", "Liters",
                "Price per liter", "Amount", "Odometer km", "Station", "Payment reference", "Notes"), rows);
    }

    private CsvReport maintenance() {
        List<List<String>> rows = new ArrayList<>();
        for (MaintenanceRecord record : maintenanceRecordRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(record.vehicle == null ? null : record.vehicle.registrationNumber,
                    record.serviceType, record.serviceDate, record.description, record.cost,
                    record.odometerKm, record.vendor, record.downtimeMinutes,
                    record.completedBy == null ? null : record.completedBy.fullName));
        }
        return report("maintenance", List.of("Vehicle", "Service type", "Service date", "Description",
                "Cost", "Odometer km", "Vendor", "Downtime minutes", "Completed by"), rows);
    }

    private CsvReport invoices() {
        List<List<String>> rows = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            rows.add(row(invoice.invoiceNumber,
                    invoice.customer == null ? null : invoice.customer.name,
                    invoice.trip == null ? null : invoice.trip.tripNumber,
                    invoice.shipment == null ? null : invoice.shipment.trackingNumber,
                    invoice.issueDate, invoice.dueDate, invoice.subtotal, invoice.taxAmount,
                    invoice.totalAmount, invoice.paidAmount, invoice.status,
                    invoice.createdBy == null ? null : invoice.createdBy.fullName, invoice.notes));
        }
        return report("invoices", List.of("Invoice number", "Customer", "Trip number", "Tracking number",
                "Issue date", "Due date", "Subtotal", "Tax", "Total", "Paid", "Status", "Created by",
                "Notes"), rows);
    }

    private CsvReport report(String dataset, List<String> headers, List<List<String>> rows) {
        StringBuilder csv = new StringBuilder();
        appendRow(csv, headers);
        rows.forEach(values -> appendRow(csv, values));
        String filename = "fleetsphere-" + dataset + "-" + LocalDate.now() + ".csv";
        return new CsvReport(filename, csv.toString());
    }

    private void appendRow(StringBuilder csv, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(cell(values.get(i)));
        }
        csv.append("\r\n");
    }

    private String cell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private List<String> row(Object... values) {
        return Arrays.stream(values).map(value -> value == null ? null : value.toString()).toList();
    }

    public record CsvReport(String filename, String content) {
    }
}
