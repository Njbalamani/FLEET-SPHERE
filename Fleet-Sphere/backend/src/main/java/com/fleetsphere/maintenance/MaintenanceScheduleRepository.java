package com.fleetsphere.maintenance;

import com.fleetsphere.common.PagedResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface MaintenanceScheduleRepository extends JpaRepository<MaintenanceSchedule, UUID>,
        JpaSpecificationExecutor<MaintenanceSchedule> {

    List<MaintenanceSchedule> findByStatusAndDueDateBefore(MaintenanceStatus status, Instant dueDate);
}
