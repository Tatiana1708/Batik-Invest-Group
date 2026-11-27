package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.StockMovementType;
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

/**
 * STK-02/03 : mouvement identifie et signe.
 * La quantite est stockee signee : entree > 0, sortie < 0, ajustement = ecart.
 * Le solde d'un article est donc la somme de ses mouvements (7.2).
 */
@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovementType type;

    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity;

    @Column(precision = 19, scale = 2)
    private BigDecimal unitCost;

    @Column(length = 240)
    private String reason;

    @Column(length = 80)
    private String reference;

    @Column(name = "source_document", length = 120)
    private String sourceDocument;

    @Column(nullable = false)
    private LocalDate movementDate = LocalDate.now();
}
