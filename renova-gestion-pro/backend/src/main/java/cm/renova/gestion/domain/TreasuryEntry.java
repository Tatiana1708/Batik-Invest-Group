package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.TreasuryDirection;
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
 * TRE-02/05 : recette, depense ou transfert. Un transfert genere deux ecritures
 * partageant transferGroup, sans double comptage dans la consolidation.
 */
@Entity
@Table(name = "treasury_entries")
@Getter
@Setter
@NoArgsConstructor
public class TreasuryEntry extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private TreasuryAccount account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TreasuryDirection direction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 80)
    private String category;

    @Column(nullable = false, length = 240)
    private String label;

    @Column(nullable = false)
    private LocalDate entryDate = LocalDate.now();

    @Column(length = 120)
    private String reference;

    @Column(nullable = false)
    private boolean reconciled = false;

    @Column(length = 40)
    private String transferGroup;

    @Column(length = 40)
    private String sourceType;

    private Long sourceId;

    /** Solde signe du mouvement pour les calculs de solde (7.2). */
    public BigDecimal signedAmount() {
        return switch (direction) {
            case RECETTE, TRANSFERT_ENTRANT -> amount;
            case DEPENSE, TRANSFERT_SORTANT -> amount.negate();
        };
    }
}
