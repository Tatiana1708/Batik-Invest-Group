package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import cm.renova.gestion.domain.InterventionConsumption;
import java.math.BigDecimal;
import java.util.List;

public interface InterventionConsumptionRepository extends JpaRepository<InterventionConsumption, Long> {
    List<InterventionConsumption> findByInterventionId(Long interventionId);

    @Query("select coalesce(sum(c.quantity * c.unitCost), 0) from InterventionConsumption c where c.intervention.id = :interventionId")
    BigDecimal totalCostByIntervention(@Param("interventionId") Long interventionId);

    @Query("select coalesce(sum(c.quantity * c.unitCost), 0) from InterventionConsumption c "
            + "where c.intervention.project.id = :projectId "
            + "and c.intervention.status <> cm.renova.gestion.domain.enums.InterventionStatus.ANNULEE")
    BigDecimal totalCostByProject(@Param("projectId") Long projectId);
}
