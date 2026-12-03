package com.fleetsphere.invoices;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.users.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payment_invoice", columnList = "invoice_id"),
        @Index(name = "idx_payment_date", columnList = "paid_at")
})
public class Payment extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    public Invoice invoice;

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public PaymentMethod method;

    @Column(name = "paid_at", nullable = false)
    public Instant paidAt;

    @Column(length = 120)
    public String reference;

    @ManyToOne
    @JoinColumn(name = "recorded_by_user_id")
    public User recordedBy;

    public Payment() {
    }
}
