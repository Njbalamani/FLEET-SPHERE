package com.fleetsphere.drivers;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DriverActivityRepository extends JpaRepository<DriverActivity, UUID> {

    List<DriverActivity> findByDriverIdOrderByOccurredAtDesc(UUID driverId);
}
