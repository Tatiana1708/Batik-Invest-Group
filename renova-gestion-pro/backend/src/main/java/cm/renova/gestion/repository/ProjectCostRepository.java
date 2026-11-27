package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import cm.renova.gestion.domain.ProjectCost;
import cm.renova.gestion.domain.enums.CostCategory;

public interface ProjectCostRepository extends JpaRepository<ProjectCost, Long> {

    List<ProjectCost> findByProjectIdOrderByCostDateDescIdDesc(Long projectId);

    @Query("select coalesce(sum(c.amount), 0) from ProjectCost c where c.project.id = :projectId")
    BigDecimal sumByProject(@Param("projectId") Long projectId);

    @Query("select c.category, coalesce(sum(c.amount), 0) from ProjectCost c "
            + "where c.project.id = :projectId group by c.category")
    List<Object[]> sumByCategory(@Param("projectId") Long projectId);

    @Query("select coalesce(sum(c.amount), 0) from ProjectCost c where c.costDate between :from and :to")
    BigDecimal sumBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
