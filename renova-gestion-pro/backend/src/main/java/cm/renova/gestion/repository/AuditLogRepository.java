package cm.renova.gestion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cm.renova.gestion.domain.AuditLog;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByOccurredAtDesc();
    List<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(String entityType, Long entityId);
}
