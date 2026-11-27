package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import cm.renova.gestion.domain.TreasuryEntry;
import cm.renova.gestion.domain.enums.TreasuryDirection;

public interface TreasuryEntryRepository extends JpaRepository<TreasuryEntry, Long> {

    List<TreasuryEntry> findByAccountIdOrderByEntryDateDescIdDesc(Long accountId);

    List<TreasuryEntry> findByEntryDateBetweenOrderByEntryDateAscIdAsc(LocalDate from, LocalDate to);

    List<TreasuryEntry> findByAccountIdAndEntryDateBetweenOrderByEntryDateAsc(Long accountId, LocalDate from, LocalDate to);

    List<TreasuryEntry> findByTransferGroup(String transferGroup);

    List<TreasuryEntry> findTop100ByOrderByEntryDateDescIdDesc();

    @Query("select coalesce(sum(e.amount), 0) from TreasuryEntry e "
            + "where e.account.id = :accountId and e.direction in :directions")
    BigDecimal sumByAccountAndDirections(@Param("accountId") Long accountId,
                                         @Param("directions") List<TreasuryDirection> directions);

    @Query("select coalesce(sum(e.amount), 0) from TreasuryEntry e "
            + "where e.account.id = :accountId and e.direction in :directions and e.entryDate < :date")
    BigDecimal sumBefore(@Param("accountId") Long accountId,
                         @Param("directions") List<TreasuryDirection> directions,
                         @Param("date") LocalDate date);

    @Query("select coalesce(sum(e.amount), 0) from TreasuryEntry e "
            + "where e.account.id = :accountId and e.direction in :directions "
            + "and e.entryDate between :from and :to")
    BigDecimal sumRange(@Param("accountId") Long accountId,
                        @Param("directions") List<TreasuryDirection> directions,
                        @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select coalesce(sum(e.amount), 0) from TreasuryEntry e "
            + "where e.direction in :directions and e.entryDate between :from and :to")
    BigDecimal sumBetween(@Param("directions") List<TreasuryDirection> directions,
                          @Param("from") LocalDate from, @Param("to") LocalDate to);
}
