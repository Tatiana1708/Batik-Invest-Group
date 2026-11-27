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

/** PRE-03 : consommation de produit, sortie de stock creee a la validation. */
@Entity
@Table(name = "intervention_consumptions")
@Getter
@Setter
@NoArgsConstructor
public class InterventionConsumption extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "intervention_id", nullable = false)
    private Intervention intervention;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity;

    @Column(precision = 19, scale = 2)
    private BigDecimal unitCost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_movement_id")
    private StockMovement stockMovement;

    public BigDecimal totalCost() {
        BigDecimal cost = unitCost == null ? article.getPurchasePrice() : unitCost;
        return cost == null ? BigDecimal.ZERO : cost.multiply(quantity);
    }
}
