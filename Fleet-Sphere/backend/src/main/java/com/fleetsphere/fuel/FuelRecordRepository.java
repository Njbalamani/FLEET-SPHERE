package com.fleetsphere.fuel;

import com.fleetsphere.common.PagedResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface FuelRecordRepository extends JpaRepository<FuelRecord, UUID>, JpaSpecificationExecutor<FuelRecord> {

    List<FuelRecord> findByVehicleIdOrderByPurchaseDateAsc(UUID vehicleId);

    List<FuelRecord> findByVehicleIdAndPurchaseDateBetween(UUID vehicleId, Instant from, Instant to);

    @Query("select coalesce(sum(f.amount), 0) from FuelRecord f where f.purchaseDate between :from and :to")
    java.math.BigDecimal sumAmountBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select coalesce(sum(f.liters), 0) from FuelRecord f where f.purchaseDate between :from and :to")
    Double sumLitersBetween(@Param("from") Instant from, @Param("to") Instant to);
}
