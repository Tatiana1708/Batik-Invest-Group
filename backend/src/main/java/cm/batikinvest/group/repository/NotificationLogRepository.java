package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.NotificationLog;
import cm.batikinvest.group.domain.enums.NotificationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findTop50ByOrderByCreatedAtDesc();

    long countByStatus(NotificationStatus status);
}
