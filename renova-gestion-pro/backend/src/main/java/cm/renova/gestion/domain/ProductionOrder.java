package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.MachineType;
import cm.renova.gestion.domain.enums.ProductionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** PRD-01 a PRD-04 : ordre de production, file d'attente et temps machine. */
@Entity
@Table(name = "production_orders")
@Getter
@Setter
@NoArgsConstructor
public class ProductionOrder extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false, length = 240)
    private String description;

    @Column(length = 120)
    private String material;

    @Column(precision = 19, scale = 3)
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(length = 120)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MachineType machine = MachineType.CNC;

    @Column(nullable = false)
    private int priority = 3;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductionStatus status = ProductionStatus.CREE;

    @Column(length = 120)
    private String operatorName;

    private LocalDate targetDate;

    @Column(precision = 19, scale = 2)
    private BigDecimal machineMinutes;

    private Instant startedAt;

    private Instant finishedAt;

    @Column(length = 600)
    private String note;
}
