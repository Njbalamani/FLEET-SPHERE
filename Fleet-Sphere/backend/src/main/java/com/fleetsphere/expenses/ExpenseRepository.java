package com.fleetsphere.expenses;

import com.fleetsphere.common.PagedResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, UUID>, JpaSpecificationExecutor<Expense> {

    boolean existsBySourceTypeAndSourceId(String sourceType, String sourceId);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.status = com.fleetsphere.expenses.ExpenseStatus.APPROVED and e.expenseDate between :from and :to")
    BigDecimal sumApprovedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.status = com.fleetsphere.expenses.ExpenseStatus.APPROVED and e.category = :category and e.expenseDate between :from and :to")
    BigDecimal sumApprovedByCategoryBetween(@Param("category") ExpenseCategory category,
                                            @Param("from") Instant from, @Param("to") Instant to);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.trip.id = :tripId")
    BigDecimal sumByTripId(@Param("tripId") UUID tripId);

    List<Expense> findByTripId(UUID tripId);
}
