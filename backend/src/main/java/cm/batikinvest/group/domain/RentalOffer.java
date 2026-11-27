package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Offre de location d'un vehicule avec sa grille tarifaire indicative. */
@Entity
@Table(name = "rental_offers")
@Getter
@Setter
@NoArgsConstructor
public class RentalOffer extends Auditable {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false, unique = true)
    private Vehicle vehicle;

    @Column(precision = 12, scale = 2)
    private BigDecimal dailyRate;

    @Column(precision = 12, scale = 2)
    private BigDecimal weeklyRate;

    @Column(precision = 12, scale = 2)
    private BigDecimal monthlyRate;

    @Column(nullable = false, length = 3)
    private String currency = "XAF";

    @Column(nullable = false)
    private boolean rateOnRequest = false;

    @Column(precision = 12, scale = 2)
    private BigDecimal depositAmount;

    @Column(nullable = false)
    private int minDurationDays = 1;

    private Integer kmIncluded;

    @Column(nullable = false)
    private boolean withDriverAvailable = false;

    @Column(length = 160)
    private String pickupZone;

    @Column(columnDefinition = "text")
    private String conditions;

    private LocalDate validUntil;

    @Column(nullable = false)
    private boolean published = false;

    public boolean hasCompleteRate() {
        return !rateOnRequest && dailyRate != null && dailyRate.signum() > 0;
    }
}
