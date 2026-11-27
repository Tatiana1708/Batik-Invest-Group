package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.ProjectBudgetLine;
import java.util.List;

public interface ProjectBudgetLineRepository extends JpaRepository<ProjectBudgetLine, Long> {
    List<ProjectBudgetLine> findByProjectIdOrderByCategoryAsc(Long projectId);
}
