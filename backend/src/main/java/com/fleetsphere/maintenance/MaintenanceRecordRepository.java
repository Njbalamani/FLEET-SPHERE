package com.fleetsphere.maintenance;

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
public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, UUID>,
        JpaSpecificationExecutor<MaintenanceRecord> {

    List<MaintenanceRecord> findByVehicleIdOrderByServiceDateDesc(UUID vehicleId);

    @Query("select coalesce(sum(m.cost), 0) from MaintenanceRecord m where m.serviceDate between :from and :to")
    java.math.BigDecimal sumCostBetween(@Param("from") Instant from, @Param("to") Instant to);
}
