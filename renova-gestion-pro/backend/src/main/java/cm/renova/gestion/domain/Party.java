package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.PartyType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** TIE-01 : tiers unique partage par tous les modules (client ou fournisseur). */
@Entity
@Table(name = "parties")
@Getter
@Setter
@NoArgsConstructor
public class Party extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PartyType type = PartyType.CLIENT;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 40)
    private String phone;

    @Column(length = 140)
    private String email;

    @Column(length = 240)
    private String address;

    @Column(length = 60)
    private String taxId;

    @Column(precision = 19, scale = 2)
    private BigDecimal creditLimit;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 500)
    private String notes;

    public String displayName() {
        return code + " — " + name;
    }
}
