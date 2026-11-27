package cm.renova.gestion.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.ProductionOrder;
import cm.renova.gestion.domain.enums.ProductionStatus;

public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, Long> {
    Optional<ProductionOrder> findByReference(String reference);
    List<ProductionOrder> findAllByOrderByTargetDateAscIdAsc();
    List<ProductionOrder> findByStatusOrderByPriorityDescTargetDateAsc(ProductionStatus status);
    List<ProductionOrder> findByStatusInOrderByPriorityDescTargetDateAsc(List<ProductionStatus> statuses);
    List<ProductionOrder> findByClientIdOrderByTargetDateDesc(Long clientId);
    long countByStatusIn(List<ProductionStatus> statuses);
}
