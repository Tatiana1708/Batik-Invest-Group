package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.enums.ProjectStatus;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    Optional<Project> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Project> findAllByOrderByCodeAsc();
    List<Project> findByStatus(ProjectStatus status);
    List<Project> findByStatusIn(List<ProjectStatus> statuses);
    long countByStatus(ProjectStatus status);
}
