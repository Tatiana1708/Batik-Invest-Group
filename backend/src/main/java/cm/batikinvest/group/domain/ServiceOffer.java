package cm.batikinvest.group.domain;

import cm.batikinvest.group.common.Auditable;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Fiche publique administrable d'une prestation. */
@Entity
@Table(name = "service_offers")
@Getter
@Setter
@NoArgsConstructor
public class ServiceOffer extends Auditable {

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ServiceCategory category;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 300)
    private String shortDescription;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String benefits;

    @Column(columnDefinition = "text")
    private String interventionZones;

    @Column(columnDefinition = "text")
    private String warranty;

    @Column(columnDefinition = "text")
    private String conditions;

    @Column(length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private int displayOrder = 0;

    @Column(nullable = false)
    private boolean published = false;
}
