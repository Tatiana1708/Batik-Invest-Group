package cm.renova.gestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** ADM-04 : parametres d'entreprise historises par les champs d'audit. */
@Entity
@Table(name = "company_settings")
@Getter
@Setter
@NoArgsConstructor
public class CompanySettings extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String companyName = "RENOVA CONSULTING BTP S.A.U.";

    @Column(length = 240)
    private String address;

    @Column(length = 40)
    private String phone;

    @Column(length = 140)
    private String email;

    @Column(length = 60)
    private String taxId;

    @Column(nullable = false, length = 8)
    private String currency = "XAF";

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultVatRate = new BigDecimal("19.25");

    @Column(nullable = false)
    private boolean vatEnabled = true;

    @Column(length = 600)
    private String invoiceFooter;

    @Column(length = 200)
    private String bankDetails;
}
