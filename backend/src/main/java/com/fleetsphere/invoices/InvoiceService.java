package com.fleetsphere.invoices;

import com.fleetsphere.audit.Audited;
import com.fleetsphere.common.BusinessException;
import com.fleetsphere.common.PagedResponse;
import com.fleetsphere.common.ResourceNotFoundException;
import com.fleetsphere.customers.Customer;
import com.fleetsphere.customers.CustomerRepository;
import com.fleetsphere.invoices.dto.InvoiceLineRequest;
import com.fleetsphere.invoices.dto.InvoiceLineResponse;
import com.fleetsphere.invoices.dto.InvoiceRequest;
import com.fleetsphere.invoices.dto.InvoiceResponse;
import com.fleetsphere.invoices.dto.PaymentRequest;
import com.fleetsphere.invoices.dto.PaymentResponse;
import com.fleetsphere.notifications.Notification;
import com.fleetsphere.notifications.NotificationService;
import com.fleetsphere.roles.Roles;
import com.fleetsphere.shipments.Shipment;
import com.fleetsphere.shipments.ShipmentRepository;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.trips.TripRepository;
import com.fleetsphere.users.User;
import com.fleetsphere.users.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InvoiceService {

    private final InvoiceRepository repository;
    private final PaymentRepository paymentRepository;
    private final CustomerRepository customerRepository;
    private final TripRepository tripRepository;
    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final BigDecimal ratePerKm;

    public InvoiceService(InvoiceRepository repository, PaymentRepository paymentRepository,
                          CustomerRepository customerRepository, TripRepository tripRepository,
                          ShipmentRepository shipmentRepository, UserRepository userRepository,
                          NotificationService notificationService,
                          @Value("${fleet.billing.rate-per-km:2.75}") BigDecimal ratePerKm) {
        this.repository = repository;
        this.paymentRepository = paymentRepository;
        this.customerRepository = customerRepository;
        this.tripRepository = tripRepository;
        this.shipmentRepository = shipmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.ratePerKm = ratePerKm;
    }

    @Transactional(readOnly = true)
    public PagedResponse<InvoiceResponse> list(Pageable pageable, InvoiceStatus status) {
        org.springframework.data.jpa.domain.Specification<Invoice> spec = (root, query, cb) ->
                status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
        return PagedResponse.from(repository.findAll(spec, pageable).map(InvoiceService::toResponse));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Audited(action = "INVOICE_GENERATED", entityType = "INVOICE")
    public InvoiceResponse generate(InvoiceRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Trip trip = request.tripId() == null ? null : tripRepository.findById(request.tripId())
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found"));
        Shipment shipment = request.shipmentId() == null ? null : shipmentRepository.findById(request.shipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found"));
        if ((request.lines() == null || request.lines().isEmpty()) && trip == null && shipment == null) {
            throw new BusinessException("Provide invoice lines, a trip, or a shipment");
        }
        Invoice invoice = new Invoice();
        invoice.invoiceNumber = generateNumber();
        invoice.customer = customer;
        invoice.trip = trip;
        invoice.shipment = shipment;
        invoice.createdBy = currentUser();
        invoice.issueDate = request.issueDate() == null ? Instant.now() : request.issueDate();
        invoice.dueDate = request.dueDate() == null ? invoice.issueDate.plus(30, ChronoUnit.DAYS) : request.dueDate();
        invoice.notes = request.notes();
        if (request.lines() != null && !request.lines().isEmpty()) {
            request.lines().forEach(line -> addLine(invoice, line));
        } else if (trip != null) {
            BigDecimal distance = BigDecimal.valueOf(trip.distanceKm == null ? 0 : trip.distanceKm);
            addLine(invoice, new InvoiceLineRequest("Trip " + trip.tripNumber + " transport services",
                    Math.max(1D, distance.doubleValue()), ratePerKm));
        } else {
            BigDecimal weight = BigDecimal.valueOf(shipment.weightKg == null ? 1 : shipment.weightKg);
            addLine(invoice, new InvoiceLineRequest("Shipment " + shipment.trackingNumber + " delivery services",
                    Math.max(1D, weight.doubleValue()), BigDecimal.valueOf(5)));
        }
        invoice.subtotal = invoice.lines.stream().map(line -> line.lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxRate = BigDecimal.valueOf(request.taxRate() == null ? 0.0 : request.taxRate());
        invoice.taxAmount = invoice.subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        invoice.totalAmount = invoice.subtotal.add(invoice.taxAmount).setScale(2, RoundingMode.HALF_UP);
        invoice.paidAmount = BigDecimal.ZERO;
        invoice.status = InvoiceStatus.ISSUED;
        Invoice saved = repository.save(invoice);
        notificationService.createForRoles(Roles.FINANCE, "INVOICE_ISSUED", "Invoice issued",
                saved.invoiceNumber + " - " + saved.totalAmount, Notification.Severity.INFO, saved.getId());
        return toResponse(saved);
    }

    @Audited(action = "PAYMENT_RECORDED", entityType = "PAYMENT")
    public PaymentResponse recordPayment(UUID invoiceId, PaymentRequest request) {
        Invoice invoice = find(invoiceId);
        if (invoice.status == InvoiceStatus.CANCELLED) {
            throw new BusinessException("Cancelled invoices cannot receive payments");
        }
        BigDecimal remaining = invoice.totalAmount.subtract(invoice.paidAmount);
        if (request.amount().compareTo(remaining) > 0) {
            throw new BusinessException("Payment exceeds outstanding invoice balance");
        }
        Payment payment = new Payment();
        payment.invoice = invoice;
        payment.amount = request.amount();
        payment.method = request.method();
        payment.paidAt = request.paidAt() == null ? Instant.now() : request.paidAt();
        payment.reference = request.reference();
        payment.recordedBy = currentUser();
        Payment saved = paymentRepository.save(payment);
        invoice.paidAmount = invoice.paidAmount.add(request.amount());
        invoice.status = invoice.paidAmount.compareTo(invoice.totalAmount) >= 0
                ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;
        repository.save(invoice);
        return toPaymentResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> payments(UUID invoiceId) {
        return paymentRepository.findByInvoiceId(invoiceId).stream().map(InvoiceService::toPaymentResponse).toList();
    }

    @Scheduled(fixedDelayString = "PT1H")
    public void markOverdue() {
        Instant now = Instant.now();
        repository.findAll().stream()
                .filter(i -> (i.status == InvoiceStatus.ISSUED || i.status == InvoiceStatus.PARTIALLY_PAID)
                        && i.dueDate.isBefore(now))
                .forEach(i -> {
                    i.status = InvoiceStatus.OVERDUE;
                    repository.save(i);
                    notificationService.createForRoles(Roles.FINANCE, "INVOICE_OVERDUE", "Invoice overdue",
                            i.invoiceNumber + " is overdue", Notification.Severity.WARNING, i.getId());
                });
    }

    private void addLine(Invoice invoice, InvoiceLineRequest request) {
        InvoiceLine line = new InvoiceLine();
        line.invoice = invoice;
        line.description = request.description();
        line.quantity = request.quantity();
        line.unitPrice = request.unitPrice().setScale(2, RoundingMode.HALF_UP);
        line.lineTotal = line.unitPrice.multiply(BigDecimal.valueOf(request.quantity())).setScale(2, RoundingMode.HALF_UP);
        invoice.lines.add(line);
    }

    private Invoice find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
    }

    private User currentUser() {
        String email = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email).orElse(null);
    }

    private String generateNumber() {
        return "INV-" + java.time.Year.now().getValue() + "-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();
    }

    public static InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.invoiceNumber, invoice.customer.getId(),
                invoice.customer.name, invoice.trip == null ? null : invoice.trip.getId(),
                invoice.shipment == null ? null : invoice.shipment.getId(), invoice.issueDate, invoice.dueDate,
                invoice.subtotal, invoice.taxAmount, invoice.totalAmount, invoice.paidAmount, invoice.status,
                invoice.notes, invoice.lines.stream().map(l -> new InvoiceLineResponse(l.getId(), l.description,
                        l.quantity, l.unitPrice, l.lineTotal)).toList(), invoice.getCreatedAt());
    }

    private static PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.invoice.getId(), payment.amount, payment.method,
                payment.paidAt, payment.reference, payment.getCreatedAt());
    }
}
