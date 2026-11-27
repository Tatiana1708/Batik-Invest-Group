package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.EmployeeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** RH-01/03 : donnees personnelles minimisees et salaire contractuel. */
@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String fullName;

    @Column(nullable = false, length = 120)
    private String position;

    @Column(length = 40)
    private String phone;

    @Column(length = 140)
    private String email;

    private LocalDate hireDate;

    @Column(precision = 19, scale = 2)
    private BigDecimal contractSalary = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeStatus status = EmployeeStatus.ACTIF;

    @Column(length = 500)
    private String notes;
}
