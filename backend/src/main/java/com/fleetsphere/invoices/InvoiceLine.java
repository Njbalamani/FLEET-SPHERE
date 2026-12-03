package com.fleetsphere.invoices;

import com.fleetsphere.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "invoice_lines")
public class InvoiceLine extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    public Invoice invoice;

    @Column(nullable = false, length = 255)
    public String description;

    @Column(nullable = false)
    public Double quantity = 1D;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    public BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    public BigDecimal lineTotal;

    public InvoiceLine() {
    }
}
