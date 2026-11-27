package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.CostCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** CHA-03 : cout reel trace (materiaux, main d'oeuvre, sous-traitance, autres). */
@Entity
@Table(name = "project_costs")
@Getter
@Setter
@NoArgsConstructor
public class ProjectCost extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CostCategory category = CostCategory.AUTRES;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate costDate = LocalDate.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Party supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "treasury_entry_id")
    private TreasuryEntry treasuryEntry;

    @Column(length = 30)
    private String origin = "MANUEL";

    @Column(length = 120)
    private String reference;
}
