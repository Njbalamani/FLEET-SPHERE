package com.fleetsphere.drivers;

import com.fleetsphere.common.PagedResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DriverRepository extends JpaRepository<Driver, UUID>, JpaSpecificationExecutor<Driver> {

    Optional<Driver> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);

    List<Driver> findByStatus(DriverStatus status);

    long countByAvailableTrue();

    long countByStatus(DriverStatus status);

    @org.springframework.data.jpa.repository.Query("select coalesce(avg(d.performanceScore), 100) from Driver d")
    Double averagePerformance();
}
