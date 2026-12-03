package com.fleetsphere.trips;

import com.fleetsphere.common.PagedResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripRepository extends JpaRepository<Trip, UUID>, JpaSpecificationExecutor<Trip> {

    boolean existsByTripNumber(String tripNumber);

    Optional<Trip> findByTripNumber(String tripNumber);

    long countByStatus(TripStatus status);

    List<Trip> findByStatus(TripStatus status);

    List<Trip> findByDriverIdOrderByScheduledDepartureDesc(UUID driverId);

    List<Trip> findByVehicleIdOrderByScheduledDepartureDesc(UUID vehicleId);

    long countByStatusIn(List<TripStatus> statuses);

    long countByCreatedAtBetween(Instant from, Instant to);

    @Query("select count(t) from Trip t where t.actualArrival between :from and :to")
    long countCompletedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select case when count(t) > 0 then true else false end from Trip t
            where t.driver.id = :driverId
              and t.status in :activeStatuses
              and t.scheduledDeparture < :end
              and t.scheduledArrival > :start
            """)
    boolean existsDriverConflict(@Param("driverId") UUID driverId,
                                 @Param("start") Instant start,
                                 @Param("end") Instant end,
                                 @Param("activeStatuses") List<TripStatus> activeStatuses);

    @Query("""
            select case when count(t) > 0 then true else false end from Trip t
            where t.vehicle.id = :vehicleId
              and t.status in :activeStatuses
              and t.scheduledDeparture < :end
              and t.scheduledArrival > :start
            """)
    boolean existsVehicleConflict(@Param("vehicleId") UUID vehicleId,
                                  @Param("start") Instant start,
                                  @Param("end") Instant end,
                                  @Param("activeStatuses") List<TripStatus> activeStatuses);
}

