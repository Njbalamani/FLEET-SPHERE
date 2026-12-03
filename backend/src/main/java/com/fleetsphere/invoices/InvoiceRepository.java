package com.fleetsphere.invoices;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    boolean existsByInvoiceNumber(String invoiceNumber);

    @Query("select coalesce(sum(i.totalAmount), 0) from Invoice i where i.status in :statuses and i.issueDate between :from and :to")
    BigDecimal sumTotalBetween(@Param("statuses") java.util.List<InvoiceStatus> statuses,
                               @Param("from") Instant from, @Param("to") Instant to);

    long countByStatus(InvoiceStatus status);
}
