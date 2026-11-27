package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Journal d'audit des operations sensibles. */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog extends Auditable {

    @Column(nullable = false, length = 160)
    private String actor;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(nullable = false, length = 60)
    private String entityType;

    @Column(length = 60)
    private String entityId;

    @Column(columnDefinition = "text")
    private String details;

    @Column(nullable = false, length = 20)
    private String result = "SUCCES";
}
