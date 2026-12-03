package com.fleetsphere.expenses;

import com.fleetsphere.common.BaseEntity;
import com.fleetsphere.drivers.Driver;
import com.fleetsphere.trips.Trip;
import com.fleetsphere.users.User;
import com.fleetsphere.vehicles.Vehicle;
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
@Table(name = "expenses", indexes = {
        @Index(name = "idx_expense_status", columnList = "status"),
        @Index(name = "idx_expense_category", columnList = "category"),
        @Index(name = "idx_expense_date", columnList = "expense_date"),
        @Index(name = "idx_expense_vehicle", columnList = "vehicle_id"),
        @Index(name = "idx_expense_source", columnList = "source_type,source_id")
})
public class Expense extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    public ExpenseCategory category;

    @Column(nullable = false, precision = 14, scale = 2)
    public BigDecimal amount;

    @Column(name = "expense_date", nullable = false)
    public Instant expenseDate;

    @Column(nullable = false, length = 255)
    public String description;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "trip_id")
    public Trip trip;

    @ManyToOne
    @JoinColumn(name = "driver_id")
    public Driver driver;

    @ManyToOne
    @JoinColumn(name = "submitted_by_user_id")
    public User submittedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public ExpenseStatus status = ExpenseStatus.PENDING;

    @ManyToOne
    @JoinColumn(name = "approved_by_user_id")
    public User approvedBy;

    @Column(name = "approved_at")
    public Instant approvedAt;

    @Column(name = "rejection_reason", length = 255)
    public String rejectionReason;

    @Column(name = "receipt_path", length = 255)
    public String receiptPath;

    @Column(name = "source_type", length = 40)
    public String sourceType;

    @Column(name = "source_id", length = 80)
    public String sourceId;

    public Expense() {
    }
}
