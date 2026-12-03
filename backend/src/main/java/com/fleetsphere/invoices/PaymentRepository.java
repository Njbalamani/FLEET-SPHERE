package com.fleetsphere.invoices;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByInvoiceId(UUID invoiceId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.paidAt between :from and :to")
    BigDecimal sumBetween(@Param("from") Instant from, @Param("to") Instant to);
}
