package cm.renova.gestion.service;

import cm.renova.gestion.common.SecurityUtils;
import cm.renova.gestion.domain.AuditLog;
import cm.renova.gestion.repository.AuditLogRepository;
import cm.renova.gestion.web.dto.AdminDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** ADM-05 : auteur, date, action et objet pour les operations sensibles. */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;

    @Transactional
    public void log(String action, String entityType, Long entityId, String details) {
        logAs(SecurityUtils.currentUsername(), action, entityType, entityId, details);
    }

    @Transactional
    public void logAs(String actor, String action, String entityType, Long entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details == null ? null : details.substring(0, Math.min(details.length(), 1000)));
        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.AuditLogDto> recent() {
        return repository.findTop100ByOrderByOccurredAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.AuditLogDto> recent(int limit) {
        int size = Math.max(1, Math.min(limit, 500));
        return repository.findAll(org.springframework.data.domain.PageRequest.of(0, size,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "occurredAt")))
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.AuditLogDto> forEntity(String entityType, Long entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByOccurredAtDesc(entityType, entityId)
                .stream().map(this::toDto).toList();
    }

    private AdminDtos.AuditLogDto toDto(AuditLog log) {
        return new AdminDtos.AuditLogDto(log.getId(), log.getActor(), log.getAction(),
                log.getEntityType(), log.getEntityId(), log.getDetails(), log.getOccurredAt());
    }
}
