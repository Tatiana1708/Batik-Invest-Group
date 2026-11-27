package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import cm.renova.gestion.domain.SalaryAdvance;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface SalaryAdvanceRepository extends JpaRepository<SalaryAdvance, Long> {
    List<SalaryAdvance> findByEmployeeIdOrderByAdvanceDateDescIdDesc(Long employeeId);
    List<SalaryAdvance> findBySettledFalseOrderByAdvanceDateAsc();

    List<SalaryAdvance> findByEmployeeIdAndAdvanceDateBetweenAndSettledFalse(Long employeeId,
                                                                             LocalDate from, LocalDate to);

    @Query("select coalesce(sum(a.amount), 0) from SalaryAdvance a "
            + "where a.employee.id = :employeeId and a.settled = false and a.advanceDate between :from and :to")
    BigDecimal unsettledTotal(@Param("employeeId") Long employeeId,
                              @Param("from") LocalDate from, @Param("to") LocalDate to);
}
