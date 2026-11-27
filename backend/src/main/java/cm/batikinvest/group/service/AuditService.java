package cm.batikinvest.group.service;

import cm.batikinvest.group.domain.AuditLog;
import cm.batikinvest.group.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String actor, String action, String entityType, Object entityId, String details) {
        record(actor, action, entityType, entityId, details, "SUCCES");
    }

    @Transactional
    public void record(String actor, String action, String entityType, Object entityId, String details, String result) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor == null || actor.isBlank() ? "SYSTEME" : actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId == null ? null : String.valueOf(entityId));
        entry.setDetails(details);
        entry.setResult(result);
        try {
            repository.save(entry);
        } catch (RuntimeException ex) {
            // Le journal ne doit jamais faire echouer l'operation metier.
            log.error("Echec d'ecriture du journal d'audit pour {} {}", action, entityId, ex);
        }
    }
}
