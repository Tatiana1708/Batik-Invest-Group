package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Reservation de location. Seul l'etat CONFIRMEE (ou EN_COURS / RETOURNEE) bloque
 * definitivement le calendrier du vehicule.
 */
@Entity
@Table(name = "rental_reservations")
@Getter
@Setter
@NoArgsConstructor
public class RentalReservation extends Auditable {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rental_offer_id")
    private RentalOffer rentalOffer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private CustomerRequest request;

    @Column(nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private LocalDateTime endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReservationStatus status = ReservationStatus.DEMANDE_RECUE;

    @Column(precision = 14, scale = 2)
    private BigDecimal agreedPriceAmount;

    @Column(nullable = false, length = 3)
    private String currency = "XAF";

    @Column(nullable = false, length = 160)
    private String createdByName;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(length = 500)
    private String overrideReason;

    /** Fin de l'option temporaire, si ce statut est utilise. */
    private LocalDateTime optionExpiresAt;
}
