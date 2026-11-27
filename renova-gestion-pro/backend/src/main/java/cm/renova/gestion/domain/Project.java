package cm.renova.gestion.domain;

import cm.renova.gestion.domain.enums.ProjectStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CHA-01 : chantier identifie par un code unique, rattache a un client. */
@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
public class Project extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party client;

    @Column(length = 200)
    private String location;

    @Column(length = 120)
    private String managerName;

    private LocalDate startDate;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.PLANIFIE;

    @Column(length = 800)
    private String description;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal progressPercent = BigDecimal.ZERO;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectBudgetLine> budgetLines = new ArrayList<>();

    public void addBudgetLine(ProjectBudgetLine line) {
        line.setProject(this);
        budgetLines.add(line);
    }

    public BigDecimal budgetTotal() {
        return budgetLines.stream()
                .map(ProjectBudgetLine::getPlannedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
