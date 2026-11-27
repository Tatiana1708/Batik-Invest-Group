package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import cm.batikinvest.group.domain.enums.ContactPreference;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Demande / prospect. Une demande n'est ni un contrat ni une reservation ferme.
 * Les montants et conditions presentes au client sont figes dans les champs snapshot.
 */
@Entity
@Table(name = "customer_requests")
@Getter
@Setter
@NoArgsConstructor
public class CustomerRequest extends Auditable {

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequestType type;

    @Column(nullable = false, length = 30)
    private String channel = "SITE_WEB";

    @Column(nullable = false, length = 160)
    private String fullName;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(length = 160)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContactPreference contactPreference = ContactPreference.TELEPHONE;

    @Column(columnDefinition = "text")
    private String message;

    @Column(length = 80)
    private String region;

    @Column(length = 80)
    private String city;

    @Column(length = 120)
    private String district;

    @Column(length = 200)
    private String landmark;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_offer_id")
    private ServiceOffer serviceOffer;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ServiceCategory serviceCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_offer_id")
    private SaleOffer saleOffer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rental_offer_id")
    private RentalOffer rentalOffer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    private LocalDateTime desiredStart;

    private LocalDateTime desiredEnd;

    private Boolean withDriver;

    @Column(precision = 14, scale = 2)
    private BigDecimal budgetAmount;

    @Column(length = 3)
    private String budgetCurrency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestPriority priority = RequestPriority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequestStatus status = RequestStatus.NOUVELLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private AppUser assignedTo;

    @Column(length = 300)
    private String sourcePage;

    @Column(nullable = false, length = 40)
    private String consentVersion;

    private Instant firstResponseAt;

    /* --- Instantane de l'offre presentee au client --- */
    @Column(precision = 14, scale = 2)
    private BigDecimal snapshotPriceAmount;

    @Column(length = 3)
    private String snapshotCurrency;

    @Column(length = 200)
    private String snapshotLabel;

    @Column(columnDefinition = "text")
    private String snapshotConditions;
}
