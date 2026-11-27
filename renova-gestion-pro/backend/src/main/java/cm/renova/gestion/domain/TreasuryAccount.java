package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.TreasuryAccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** TRE-01 : compte caisse ou banque avec solde d'ouverture documente. */
@Entity
@Table(name = "treasury_accounts")
@Getter
@Setter
@NoArgsConstructor
public class TreasuryAccount extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TreasuryAccountType type = TreasuryAccountType.CAISSE;

    @Column(nullable = false, length = 8)
    private String currency = "XAF";

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(length = 120)
    private String bankReference;

    @Column(nullable = false)
    private boolean active = true;
}
