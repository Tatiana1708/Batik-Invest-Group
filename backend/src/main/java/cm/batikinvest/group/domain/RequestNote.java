package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Note interne ou message client rattache a une demande. Jamais exposee publiquement. */
@Entity
@Table(name = "request_notes")
@Getter
@Setter
@NoArgsConstructor
public class RequestNote extends Auditable {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private CustomerRequest request;

    @Column(nullable = false, length = 160)
    private String authorName;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Column(nullable = false)
    private boolean internal = true;
}
