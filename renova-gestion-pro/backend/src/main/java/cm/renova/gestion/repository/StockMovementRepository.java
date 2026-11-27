package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import cm.renova.gestion.domain.StockMovement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByArticleIdOrderByMovementDateDescIdDesc(Long articleId);

    List<StockMovement> findTop100ByOrderByCreatedAtDescIdDesc();

    List<StockMovement> findByMovementDateBetweenOrderByMovementDateAsc(LocalDate from, LocalDate to);

    @Query("select coalesce(sum(m.quantity), 0) from StockMovement m where m.article.id = :articleId")
    BigDecimal balance(@Param("articleId") Long articleId);

    @Query("select m from StockMovement m where m.sourceDocument = :reference order by m.id asc")
    List<StockMovement> findBySourceDocument(@Param("reference") String reference);
}
