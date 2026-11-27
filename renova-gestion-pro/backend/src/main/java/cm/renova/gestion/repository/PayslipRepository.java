package cm.renova.gestion.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.Payslip;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    Optional<Payslip> findByEmployeeIdAndPeriodYearAndPeriodMonth(Long employeeId, int periodYear, int periodMonth);
    List<Payslip> findByPeriodYearAndPeriodMonthOrderByEmployeeFullNameAsc(int periodYear, int periodMonth);
    List<Payslip> findByEmployeeIdOrderByPeriodYearDescPeriodMonthDesc(Long employeeId);
}
