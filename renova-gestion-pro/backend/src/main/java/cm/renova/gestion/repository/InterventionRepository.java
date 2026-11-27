package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import cm.renova.gestion.domain.Intervention;
import cm.renova.gestion.domain.enums.InterventionStatus;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {
    Optional<Intervention> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    List<Intervention> findAllByOrderByPlannedDateDescIdDesc();
    List<Intervention> findByStatus(InterventionStatus status);
    List<Intervention> findByProjectId(Long projectId);
    List<Intervention> findByProjectIdAndStatusIn(Long projectId, List<InterventionStatus> statuses);

    @Query("select coalesce(sum(i.laborCost), 0) from Intervention i "
            + "where i.project.id = :projectId and i.status <> cm.renova.gestion.domain.enums.InterventionStatus.ANNULEE")
    BigDecimal sumLaborByProject(@Param("projectId") Long projectId);
}
