package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.VehicleUnavailability;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleUnavailabilityRepository extends JpaRepository<VehicleUnavailability, Long> {

    List<VehicleUnavailability> findByVehicleIdOrderByStartAtDesc(Long vehicleId);

    List<VehicleUnavailability> findAllByOrderByStartAtDesc();

    @Query("""
            select u from VehicleUnavailability u
            where u.vehicle.id = :vehicleId
              and u.startAt < :endAt
              and u.endAt > :startAt
            order by u.startAt
            """)
    List<VehicleUnavailability> findOverlaps(@Param("vehicleId") Long vehicleId,
                                             @Param("startAt") LocalDateTime startAt,
                                             @Param("endAt") LocalDateTime endAt);

    @Query("""
            select u from VehicleUnavailability u
            where u.startAt <= :at and u.endAt > :at
            """)
    List<VehicleUnavailability> findActiveAt(@Param("at") LocalDateTime at);
}
