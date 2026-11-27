package cm.renova.gestion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** RH-03 : avance sur salaire, visible uniquement aux profils autorises. */
@Entity
@Table(name = "salary_advances")
@Getter
@Setter
@NoArgsConstructor
public class SalaryAdvance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate advanceDate = LocalDate.now();

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 300)
    private String reason;

    @Column(nullable = false)
    private boolean settled = false;
}
