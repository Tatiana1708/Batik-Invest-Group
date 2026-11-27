package cm.renova.gestion.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.Employee;
import cm.renova.gestion.domain.enums.EmployeeStatus;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Employee> findAllByOrderByFullNameAsc();
    List<Employee> findByStatus(EmployeeStatus status);
    List<Employee> findByFullNameContainingIgnoreCaseOrderByFullNameAsc(String name);
}
