package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.EmployeeAssignment;
import java.util.List;

public interface EmployeeAssignmentRepository extends JpaRepository<EmployeeAssignment, Long> {
    List<EmployeeAssignment> findByProjectIdOrderByStartDateDesc(Long projectId);
    List<EmployeeAssignment> findByEmployeeIdOrderByStartDateDesc(Long employeeId);
}
