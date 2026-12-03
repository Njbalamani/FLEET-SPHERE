package com.fleetsphere.vehicles;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VehicleAssignmentRepository extends JpaRepository<VehicleAssignment, UUID> {

    Optional<VehicleAssignment> findByVehicleIdAndActiveTrue(UUID vehicleId);

    List<VehicleAssignment> findByDriverIdAndActiveTrue(UUID driverId);

    List<VehicleAssignment> findByVehicleId(UUID vehicleId);
}
