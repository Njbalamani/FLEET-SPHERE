package com.fleetsphere.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MaintenancePartRepository extends JpaRepository<MaintenancePart, UUID> {

    List<MaintenancePart> findByMaintenanceRecordId(UUID maintenanceRecordId);
}
