package com.fleetsphere.invoices;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.customers.Customer;
import com.fleetsphere.shipments.Shipment;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.users.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices", indexes = {
        @Index(name = "idx_invoice_number", columnList = "invoice_number"),
        @Index(name = "idx_invoice_status", columnList = "status"),
        @Index(name = "idx_invoice_customer", columnList = "customer_id")
})
public class Invoice extends BaseEntity {

    @Column(name = "invoice_number", nullable = false, unique = true, length = 50)
    public String invoiceNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    public Customer customer;

    @ManyToOne
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @ManyToOne
    @JoinColumn(name = "shipment_id")
    public Shipment shipment;

    @ManyToOne
    @JoinColumn(name = "created_by_user_id")
    public User createdBy;

    @Column(name = "issue_date", nullable = false)
    public Instant issueDate;

    @Column(name = "due_date", nullable = false)
    public Instant dueDate;

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    public BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    public BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    public BigDecimal paidAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(columnDefinition = "TEXT")
    public String notes;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<InvoiceLine> lines = new ArrayList<>();

    public Invoice() {
    }
}
