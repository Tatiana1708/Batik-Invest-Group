package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.RentalReservation;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RentalReservationRepository extends JpaRepository<RentalReservation, Long> {

    List<RentalReservation> findAllByOrderByStartAtDesc();

    List<RentalReservation> findByStatusIn(Collection<ReservationStatus> statuses);

    long countByStatus(ReservationStatus status);

    /**
     * Recherche les periodes bloquantes qui chevauchent [start, end).
     * Regle : startA < endB && endA > startB.
     */
    @Query("""
            select r from RentalReservation r
            where r.vehicle.id = :vehicleId
              and r.status in (cm.batikinvest.group.domain.enums.ReservationStatus.CONFIRMEE,
                               cm.batikinvest.group.domain.enums.ReservationStatus.EN_COURS,
                               cm.batikinvest.group.domain.enums.ReservationStatus.RETOURNEE)
              and (:excludeId is null or r.id <> :excludeId)
              and r.startAt < :endAt
              and r.endAt > :startAt
            order by r.startAt
            """)
    List<RentalReservation> findBlockingOverlaps(@Param("vehicleId") Long vehicleId,
                                                 @Param("startAt") LocalDateTime startAt,
                                                 @Param("endAt") LocalDateTime endAt,
                                                 @Param("excludeId") Long excludeId);

    @Query("""
            select r from RentalReservation r
            where r.status = cm.batikinvest.group.domain.enums.ReservationStatus.CONFIRMEE
              and r.startAt >= :from and r.startAt < :to
            order by r.startAt
            """)
    List<RentalReservation> findConfirmedStartingBetween(@Param("from") LocalDateTime from,
                                                         @Param("to") LocalDateTime to);

    List<RentalReservation> findByStatusAndOptionExpiresAtBefore(ReservationStatus status, LocalDateTime at);
}
