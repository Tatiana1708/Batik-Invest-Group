package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.EnrollmentStatus;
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
import java.time.LocalDate;

/** FOR-03/04 : inscription, participation et numero d'attestation. */
@Entity
@Table(name = "enrollments")
@Getter
@Setter
@NoArgsConstructor
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private TrainingSession session;

    @Column(nullable = false, length = 160)
    private String learnerName;

    @Column(length = 40)
    private String phone;

    @Column(length = 140)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.INSCRIT;

    @Column(nullable = false)
    private boolean attended = false;

    @Column(precision = 5, scale = 2)
    private BigDecimal score;

    @Column(length = 40)
    private String certificateNumber;

    private LocalDate certificateIssuedAt;

    @Column(length = 500)
    private String note;
}
