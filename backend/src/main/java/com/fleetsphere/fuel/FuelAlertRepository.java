package com.fleetsphere.fuel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FuelAlertRepository extends JpaRepository<FuelAlert, UUID> {

    List<FuelAlert> findTop100ByOrderByOccurredAtDesc();
}
