package com.fleetsphere.config;

import com.fleetsphere.customers.Customer;
import com.fleetsphere.customers.CustomerRepository;
import com.fleetsphere.drivers.Driver;
import com.fleetsphere.drivers.DriverRepository;
import com.fleetsphere.drivers.DriverStatus;
import com.fleetsphere.drivers.VerificationStatus;
import com.fleetsphere.expenses.Expense;
import com.fleetsphere.expenses.ExpenseCategory;
import com.fleetsphere.expenses.ExpenseRepository;
import com.fleetsphere.expenses.ExpenseStatus;
import com.fleetsphere.fuel.FuelRecord;
import com.fleetsphere.fuel.FuelRecordRepository;
import com.fleetsphere.invoices.Invoice;
import com.fleetsphere.invoices.InvoiceLine;
import com.fleetsphere.invoices.InvoiceRepository;
import com.fleetsphere.invoices.InvoiceStatus;
import com.fleetsphere.maintenance.MaintenanceRecord;
import com.fleetsphere.maintenance.MaintenanceRecordRepository;
import com.fleetsphere.maintenance.ServiceType;
import com.fleetsphere.routes.Route;
import com.fleetsphere.routes.RouteRepository;
import com.fleetsphere.shipments.Shipment;
import com.fleetsphere.shipments.ShipmentRepository;
import com.fleetsphere.shipments.ShipmentStatus;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.trips.TripStatus;
import com.fleetsphere.users.Role;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import com.fleetsphere.vehicles.Vehicle;
import com.fleetsphere.vehicles.VehicleAssignment;
import com.fleetsphere.vehicles.VehicleAssignmentRepository;
import com.fleetsphere.vehicles.VehicleCategory;
import com.fleetsphere.vehicles.VehicleRepository;
import com.fleetsphere.vehicles.VehicleStatus;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@ConditionalOnProperty(name = "fleet.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final VehicleAssignmentRepository assignmentRepository;
    private final RouteRepository routeRepository;
    private final CustomerRepository customerRepository;
    private final TripRepository tripRepository;
    private final FuelRecordRepository fuelRepository;
    private final MaintenanceRecordRepository maintenanceRepository;
    private final ShipmentRepository shipmentRepository;
    private final ExpenseRepository expenseRepository;
    private final InvoiceRepository invoiceRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, DriverRepository driverRepository,
                      VehicleRepository vehicleRepository, VehicleAssignmentRepository assignmentRepository,
                      RouteRepository routeRepository, CustomerRepository customerRepository,
                      TripRepository tripRepository, FuelRecordRepository fuelRepository,
                      MaintenanceRecordRepository maintenanceRepository, ShipmentRepository shipmentRepository,
                      ExpenseRepository expenseRepository, InvoiceRepository invoiceRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
        this.assignmentRepository = assignmentRepository;
        this.routeRepository = routeRepository;
        this.customerRepository = customerRepository;
        this.tripRepository = tripRepository;
        this.fuelRepository = fuelRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.shipmentRepository = shipmentRepository;
        this.expenseRepository = expenseRepository;
        this.invoiceRepository = invoiceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        User admin = user("admin@fleetsphere.com", "Admin@12345", "Aarav Mehta", Role.SUPER_ADMIN, "EMP-001");
        User fleetManager = user("manager@fleetsphere.com", "Manager@12345", "Priya Raman", Role.FLEET_MANAGER, "EMP-002");
        User operations = user("ops@fleetsphere.com", "Ops@12345", "Karthik Rao", Role.OPERATIONS_MANAGER, "EMP-003");
        User finance = user("finance@fleetsphere.com", "Finance@12345", "Sneha Iyer", Role.FINANCE_OFFICER, "EMP-004");
        User engineer = user("maintenance@fleetsphere.com", "Maint@12345", "Vikram Shah", Role.MAINTENANCE_ENGINEER, "EMP-005");
        User driverUser1 = user("driver1@fleetsphere.com", "Driver@12345", "Rahul Kumar", Role.DRIVER, "EMP-006");
        User driverUser2 = user("driver2@fleetsphere.com", "Driver@12345", "Meena Das", Role.DRIVER, "EMP-007");

        Driver driver1 = driver(driverUser1, "DL-TN-2021-001", LocalDate.now().plusYears(2));
        Driver driver2 = driver(driverUser2, "DL-KA-2020-014", LocalDate.now().plusYears(1));

        Vehicle v1 = vehicle("1HGCM82633A004352", "TN-01-FS-1001", "Toyota", "Hilux", 2022,
                VehicleCategory.TRUCK, VehicleStatus.AVAILABLE, 48250D);
        Vehicle v2 = vehicle("1FTFW1ET5DFC10312", "KA-05-FS-2002", "Ford", "Transit", 2021,
                VehicleCategory.VAN, VehicleStatus.AVAILABLE, 62400D);
        Vehicle v3 = vehicle("2T1BURHE0JC034123", "TN-09-FS-3003", "Hyundai", "Creta", 2023,
                VehicleCategory.SUV, VehicleStatus.AVAILABLE, 18400D);
        Vehicle v4 = vehicle("3VW2B7AJ5HM400123", "MH-12-FS-4004", "Volkswagen", "Amarok", 2020,
                VehicleCategory.TRUCK, VehicleStatus.AVAILABLE, 88750D);

        Customer customer1 = customer("Nova Retail Pvt Ltd", "logistics@novaretail.example", "+91 98400 11111",
                "Guindy, Chennai", "Nova Retail");
        Customer customer2 = customer("Orbit Electronics", "supply@orbit.example", "+91 99000 22222",
                "Whitefield, Bengaluru", "Orbit Electronics");

        Route route1 = route("Chennai to Bengaluru", "Chennai", "Bengaluru", 13.0827, 80.2707,
                12.9716, 77.5946, 346D, 360, 1200D);
        Route route2 = route("Chennai to Hyderabad", "Chennai", "Hyderabad", 13.0827, 80.2707,
                17.3850, 78.4867, 626D, 660, 1800D);
        Route route3 = route("Bengaluru to Coimbatore", "Bengaluru", "Coimbatore", 12.9716, 77.5946,
                11.0168, 76.9558, 363D, 390, 0D);

        Instant now = Instant.now();
        Trip completed = new Trip();
        completed.tripNumber = "TRP-" + java.time.Year.now().getValue() + "-SEED01";
        completed.title = "Nova Retail Chennai-Bengaluru delivery";
        completed.requestedBy = operations;
        completed.vehicle = v1;
        completed.driver = driver1;
        completed.pickupLocation = "Chennai";
        completed.destinationLocation = "Bengaluru";
        completed.scheduledDeparture = now.minus(8, ChronoUnit.DAYS);
        completed.scheduledArrival = now.minus(7, ChronoUnit.DAYS);
        completed.actualDeparture = now.minus(8, ChronoUnit.DAYS);
        completed.actualArrival = now.minus(7, ChronoUnit.DAYS).minus(2, ChronoUnit.HOURS);
        completed.distanceKm = 346D;
        completed.status = TripStatus.COMPLETED;
        completed.cargoDescription = "Retail electronics";
        tripRepository.save(completed);

        Trip active = new Trip();
        active.tripNumber = "TRP-" + java.time.Year.now().getValue() + "-SEED02";
        active.title = "Orbit Electronics urgent shipment";
        active.requestedBy = fleetManager;
        active.vehicle = v2;
        active.driver = driver2;
        active.pickupLocation = "Bengaluru";
        active.destinationLocation = "Coimbatore";
        active.scheduledDeparture = now.minus(2, ChronoUnit.HOURS);
        active.scheduledArrival = now.plus(5, ChronoUnit.HOURS);
        active.actualDeparture = now.minus(2, ChronoUnit.HOURS);
        active.distanceKm = 363D;
        active.status = TripStatus.IN_PROGRESS;
        active.cargoDescription = "Consumer electronics";
        tripRepository.save(active);

        v2.status = VehicleStatus.ASSIGNED;
        driver2.available = false;
        vehicleRepository.save(v2);
        driverRepository.save(driver2);
        VehicleAssignment assignment = new VehicleAssignment();
        assignment.vehicle = v2;
        assignment.driver = driver2;
        assignment.startAt = active.actualDeparture;
        assignment.active = true;
        assignment.notes = "Assigned to " + active.tripNumber;
        assignmentRepository.save(assignment);

        fuel(v1, completed, 50D, 1.85D, 48_600D, now.minus(6, ChronoUnit.DAYS));
        fuel(v2, active, 42D, 1.92D, 63_000D, now.minus(1, ChronoUnit.DAYS));
        fuel(v4, null, 60D, 1.80D, 89_400D, now.minus(15, ChronoUnit.DAYS));

        MaintenanceRecord maintenance = new MaintenanceRecord();
        maintenance.vehicle = v4;
        maintenance.serviceType = ServiceType.BRAKE_SERVICE;
        maintenance.serviceDate = now.minus(10, ChronoUnit.DAYS);
        maintenance.description = "Front brake pad replacement and inspection";
        maintenance.cost = 420D;
        maintenance.odometerKm = 88_000D;
        maintenance.vendor = "AutoCare Works";
        maintenance.downtimeMinutes = 240;
        maintenanceCompletedBy(maintenance, engineer);
        maintenanceRepository.save(maintenance);

        Shipment shipment1 = shipment(customer1, completed, "Chennai", "Bengaluru",
                ShipmentStatus.OUT_FOR_DELIVERY, now.minus(7, ChronoUnit.DAYS), 120D);
        Shipment shipment2 = shipment(customer2, active, "Bengaluru", "Coimbatore",
                ShipmentStatus.IN_TRANSIT, now.plus(5, ChronoUnit.HOURS), 45D);

        expense(ExpenseCategory.FUEL, new BigDecimal("92.50"), now.minus(6, ChronoUnit.DAYS),
                "Fuel purchase for TN-01-FS-1001", v1, completed, admin, ExpenseStatus.APPROVED, finance);
        expense(ExpenseCategory.MAINTENANCE, new BigDecimal("420.00"), now.minus(10, ChronoUnit.DAYS),
                "Brake service for MH-12-FS-4004", v4, null, engineer, ExpenseStatus.APPROVED, finance);
        expense(ExpenseCategory.DRIVER_ALLOWANCE, new BigDecimal("75.00"), now.minus(7, ChronoUnit.DAYS),
                "Driver allowance for completed trip", v1, completed, operations, ExpenseStatus.PENDING, null);

        Invoice invoice = new Invoice();
        invoice.invoiceNumber = "INV-" + java.time.Year.now().getValue() + "-SEED01";
        invoice.customer = customer1;
        invoice.trip = completed;
        invoice.shipment = shipment1;
        invoice.createdBy = finance;
        invoice.issueDate = now.minus(6, ChronoUnit.DAYS);
        invoice.dueDate = now.plus(24, ChronoUnit.DAYS);
        InvoiceLine line = new InvoiceLine();
        line.invoice = invoice;
        line.description = "Chennai-Bengaluru freight service";
        line.quantity = 1D;
        line.unitPrice = new BigDecimal("950.00");
        line.lineTotal = new BigDecimal("950.00");
        invoice.lines.add(line);
        invoice.subtotal = new BigDecimal("950.00");
        invoice.taxAmount = new BigDecimal("171.00");
        invoice.totalAmount = new BigDecimal("1121.00");
        invoice.paidAmount = new BigDecimal("500.00");
        invoice.status = InvoiceStatus.PARTIALLY_PAID;
        invoiceRepository.save(invoice);
    }

    private User user(String email, String password, String name, Role role, String employeeCode) {
        User user = new User();
        user.email = email;
        user.passwordHash = passwordEncoder.encode(password);
        user.fullName = name;
        user.role = role;
        user.employeeCode = employeeCode;
        user.department = role.name().replace('_', ' ');
        user.jobTitle = role.name();
        return userRepository.save(user);
    }

    private Driver driver(User user, String licenseNumber, LocalDate expiry) {
        Driver driver = new Driver();
        driver.user = user;
        driver.licenseNumber = licenseNumber;
        driver.licenseIssuer = "Regional Transport Authority";
        driver.licenseExpiry = expiry;
        driver.verificationStatus = VerificationStatus.VERIFIED;
        driver.status = DriverStatus.ACTIVE;
        driver.available = true;
        driver.hireDate = LocalDate.now().minusYears(3);
        driver.performanceScore = 96D;
        driver.totalTrips = 48;
        driver.onTimeDeliveries = 46;
        return driverRepository.save(driver);
    }

    private Vehicle vehicle(String vin, String registration, String make, String model, int year,
                            VehicleCategory category, VehicleStatus status, double odometer) {
        Vehicle vehicle = new Vehicle();
        vehicle.vin = vin;
        vehicle.registrationNumber = registration;
        vehicle.make = make;
        vehicle.model = model;
        vehicle.modelYear = year;
        vehicle.category = category;
        vehicle.status = status;
        vehicle.odometerKm = odometer;
        vehicle.registrationExpiry = Instant.now().plus(300, ChronoUnit.DAYS);
        vehicle.insuranceProvider = "SecureDrive Insurance";
        vehicle.insurancePolicyNumber = "POL-" + registration;
        vehicle.insuranceExpiry = Instant.now().plus(200, ChronoUnit.DAYS);
        return vehicleRepository.save(vehicle);
    }

    private Customer customer(String name, String email, String phone, String address, String company) {
        Customer customer = new Customer();
        customer.name = name;
        customer.email = email;
        customer.phone = phone;
        customer.address = address;
        customer.company = company;
        return customerRepository.save(customer);
    }

    private Route route(String name, String origin, String destination, double olat, double olon,
                        double dlat, double dlon, double distance, int minutes, double toll) {
        Route route = new Route();
        route.routeNumber = "RTE-" + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        route.name = name;
        route.origin = origin;
        route.destination = destination;
        route.originLatitude = olat;
        route.originLongitude = olon;
        route.destinationLatitude = dlat;
        route.destinationLongitude = dlon;
        route.distanceKm = distance;
        route.estimatedMinutes = minutes;
        route.tollCost = toll;
        return routeRepository.save(route);
    }

    private void fuel(Vehicle vehicle, Trip trip, double liters, double pricePerLiter,
                      double odometer, Instant date) {
        FuelRecord record = new FuelRecord();
        record.vehicle = vehicle;
        record.trip = trip;
        record.liters = liters;
        record.pricePerLiter = pricePerLiter;
        record.amount = Math.round(liters * pricePerLiter * 100D) / 100D;
        record.odometerKm = odometer;
        record.purchaseDate = date;
        record.station = "FleetFuel Station";
        record.paymentReference = "FUEL-" + java.util.UUID.randomUUID().toString().substring(0, 6);
        fuelRepository.save(record);
    }

    private void maintenanceCompletedBy(MaintenanceRecord record, User user) {
        record.completedBy = user;
    }

    private Shipment shipment(Customer customer, Trip trip, String origin, String destination,
                              ShipmentStatus status, Instant scheduled, double weight) {
        Shipment shipment = new Shipment();
        shipment.trackingNumber = "FS-" + java.time.Year.now().getValue() + "-"
                + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        shipment.customer = customer;
        shipment.trip = trip;
        shipment.origin = origin;
        shipment.destination = destination;
        shipment.scheduledDelivery = scheduled;
        shipment.weightKg = weight;
        shipment.status = status;
        return shipmentRepository.save(shipment);
    }

    private void expense(ExpenseCategory category, BigDecimal amount, Instant date, String description,
                         Vehicle vehicle, Trip trip, User submittedBy, ExpenseStatus status, User approvedBy) {
        Expense expense = new Expense();
        expense.category = category;
        expense.amount = amount;
        expense.expenseDate = date;
        expense.description = description;
        expense.vehicle = vehicle;
        expense.trip = trip;
        expense.submittedBy = submittedBy;
        expense.status = status;
        expense.approvedBy = approvedBy;
        if (approvedBy != null) expense.approvedAt = Instant.now();
        expenseRepository.save(expense);
    }
}
