package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Immobilisation d'un vehicule (maintenance, indisponibilite). */
@Entity
@Table(name = "vehicle_unavailabilities")
@Getter
@Setter
@NoArgsConstructor
public class VehicleUnavailability extends Auditable {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false, length = 300)
    private String reason;

    @Column(nullable = false, length = 160)
    private String createdByName;
}
