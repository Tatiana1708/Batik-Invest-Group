package cm.renova.gestion.domain;

import cm.renova.gestion.common.Money;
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

/** Ligne : montant = quantite x prix unitaire, remise de ligne puis taxe (DOC-01, 7.2). */
@Entity
@Table(name = "document_lines")
@Getter
@Setter
@NoArgsConstructor
public class DocumentLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private CommercialDocument document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id")
    private Article article;

    @Column(nullable = false, length = 240)
    private String designation;

    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal discountRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal vatRate = BigDecimal.ZERO;

    @Column(precision = 19, scale = 3)
    private BigDecimal receivedQuantity = BigDecimal.ZERO;

    @Column(nullable = false)
    private int position;

    /** Brut avant remise de ligne. */
    public BigDecimal grossAmount() {
        return Money.multiply(quantity, unitPrice);
    }

    public BigDecimal lineDiscount() {
        return Money.percentage(grossAmount(), discountRate);
    }

    /** Net hors taxe de la ligne. */
    public BigDecimal netAmount() {
        return Money.round(grossAmount().subtract(lineDiscount()));
    }

    public BigDecimal taxAmount() {
        return Money.percentage(netAmount(), vatRate);
    }
}
