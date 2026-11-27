package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.RequestStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestStatusHistoryRepository extends JpaRepository<RequestStatusHistory, Long> {

    List<RequestStatusHistory> findByRequestIdOrderByCreatedAtDesc(Long requestId);

    List<RequestStatusHistory> findByRequestIdAndVisibleToCustomerTrueOrderByCreatedAtDesc(Long requestId);
}
