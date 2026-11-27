package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.OwnerType;
import cm.batikinvest.group.domain.enums.TransmissionType;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fiche technique centralisee d'un vehicule (vente et/ou location). */
@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
public class Vehicle extends Auditable {

    @Column(nullable = false, unique = true, length = 40)
    private String internalReference;

    @Column(nullable = false, length = 60)
    private String brand;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "model_year", nullable = false)
    private int year;

    private Integer mileageKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FuelType fuel = FuelType.INCONNU;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransmissionType transmission = TransmissionType.INCONNU;

    private Integer seats;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OwnerType ownerType = OwnerType.PROPRE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleStatus status = VehicleStatus.DISPONIBLE;

    /** Date de derniere verification du prix et de la disponibilite. */
    private LocalDate lastVerifiedAt;

    @Column(length = 120)
    private String location;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "vehicle_images", joinColumns = @JoinColumn(name = "vehicle_id"))
    @Column(name = "url", length = 500)
    private List<String> imageUrls = new ArrayList<>();

    public String label() {
        return brand + " " + model + " (" + year + ")";
    }
}
