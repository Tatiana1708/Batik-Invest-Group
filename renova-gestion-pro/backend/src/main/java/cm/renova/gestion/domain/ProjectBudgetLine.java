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

/** CHA-02 : budget previsionnel par categorie. */
@Entity
@Table(name = "project_budget_lines")
@Getter
@Setter
@NoArgsConstructor
public class ProjectBudgetLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CostCategory category = CostCategory.MATERIAUX;

    @Column(nullable = false, length = 160)
    private String label;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal plannedAmount = BigDecimal.ZERO;
}
