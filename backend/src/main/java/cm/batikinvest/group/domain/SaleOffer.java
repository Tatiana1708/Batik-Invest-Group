package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import cm.batikinvest.group.domain.enums.SaleOfferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Annonce de vente d'un vehicule. */
@Entity
@Table(name = "sale_offers")
@Getter
@Setter
@NoArgsConstructor
public class SaleOffer extends Auditable {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false, unique = true)
    private Vehicle vehicle;

    @Column(precision = 14, scale = 2)
    private BigDecimal priceAmount;

    @Column(nullable = false, length = 3)
    private String currency = "XAF";

    @Column(nullable = false)
    private boolean priceOnRequest = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SaleOfferStatus status = SaleOfferStatus.BROUILLON;

    @Column(nullable = false)
    private boolean published = false;

    private Instant publishedAt;

    private LocalDate validUntil;

    @Column(columnDefinition = "text")
    private String conditions;
}
