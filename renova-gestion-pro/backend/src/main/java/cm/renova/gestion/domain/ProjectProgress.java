package cm.renova.gestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** CHA-04 : avancement historise avec auteur et date. */
@Entity
@Table(name = "project_progress")
@Getter
@Setter
@NoArgsConstructor
public class ProjectProgress extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal progressPercent;

    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private LocalDate reportedOn = LocalDate.now();

    @Column(length = 120)
    private String reportedBy;
}
