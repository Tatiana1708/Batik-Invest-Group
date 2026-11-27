package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.InterventionStatus;
import cm.renova.gestion.domain.enums.InterventionType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PRE-01/04 : fiche de prestation rattachee a un chantier ou un client. */
@Entity
@Table(name = "interventions")
@Getter
@Setter
@NoArgsConstructor
public class Intervention extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InterventionType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party client;

    @Column(nullable = false, length = 240)
    private String description;

    @Column(precision = 19, scale = 3)
    private BigDecimal area;

    @Column(precision = 19, scale = 3)
    private BigDecimal quantity;

    @Column(length = 20)
    private String unit = "M2";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id")
    private Article serviceArticle;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal laborCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal billedAmount = BigDecimal.ZERO;

    @Column(length = 120)
    private String team;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterventionStatus status = InterventionStatus.A_PLANIFIER;

    private LocalDate plannedDate;

    private LocalDate completedDate;

    @Column(length = 500)
    private String note;

    @OneToMany(mappedBy = "intervention", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InterventionConsumption> consumptions = new ArrayList<>();

    public void addConsumption(InterventionConsumption consumption) {
        consumption.setIntervention(this);
        consumptions.add(consumption);
    }
}
