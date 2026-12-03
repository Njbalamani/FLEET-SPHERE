package com.fleetsphere.routes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GpsPositionRepository extends JpaRepository<GpsPosition, UUID> {

    List<GpsPosition> findTop100ByVehicleIdOrderByRecordedAtDesc(UUID vehicleId);

    List<GpsPosition> findByTripIdOrderByRecordedAtAsc(UUID tripId);
}
