package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.common.SecurityUtils;
import cm.renova.gestion.domain.Employee;
import cm.renova.gestion.domain.EmployeeAssignment;
import cm.renova.gestion.domain.Party;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.ProjectBudgetLine;
import cm.renova.gestion.domain.ProjectCost;
import cm.renova.gestion.domain.ProjectProgress;
import cm.renova.gestion.domain.enums.CostCategory;
import cm.renova.gestion.domain.enums.DocumentStatus;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.ProjectStatus;
import cm.renova.gestion.repository.CommercialDocumentRepository;
import cm.renova.gestion.repository.EmployeeAssignmentRepository;
import cm.renova.gestion.repository.EmployeeRepository;
import cm.renova.gestion.repository.InterventionConsumptionRepository;
import cm.renova.gestion.repository.InterventionRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.ProjectBudgetLineRepository;
import cm.renova.gestion.repository.ProjectCostRepository;
import cm.renova.gestion.repository.ProjectProgressRepository;
import cm.renova.gestion.repository.ProjectRepository;
import cm.renova.gestion.web.dto.ProjectDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * CHA-01 a CHA-07.
 * Marge proposee (a confirmer par RENOVA) = revenus factures valides - couts reels affectes,
 * les couts reels incluant les depenses saisies, la main d'oeuvre des prestations et les
 * produits consommes valorises au prix d'achat.
 */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectBudgetLineRepository budgetLineRepository;
    private final ProjectCostRepository costRepository;
    private final ProjectProgressRepository progressRepository;
    private final EmployeeAssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final PartyRepository partyRepository;
    private final CommercialDocumentRepository documentRepository;
    private final InterventionRepository interventionRepository;
    private final InterventionConsumptionRepository consumptionRepository;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<ProjectDtos.ProjectSummaryDto> list(ProjectStatus status) {
        List<Project> projects = status == null ? projectRepository.findAllByOrderByCodeAsc()
                : projectRepository.findByStatus(status);
        return projects.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectDto get(Long id) {
        return toDto(requireProject(id));
    }

    @Transactional(readOnly = true)
    public Project requireProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Chantier introuvable : " + id));
    }

    @Transactional
    public ProjectDtos.ProjectDto create(ProjectDtos.CreateProjectRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? numberingService.nextReference("CHA", LocalDate.now().getYear(),
                        candidate -> projectRepository.existsByCodeIgnoreCase(candidate))
                : request.code().trim();
        if (projectRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Le code chantier " + code + " existe deja.");
        }
        Project project = new Project();
        project.setCode(code);
        project.setName(request.name());
        project.setClient(resolveClient(request.clientId()));
        project.setLocation(request.location());
        project.setManagerName(request.managerName());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        project.setDescription(request.description());
        project.setStatus(ProjectStatus.PLANIFIE);
        if (request.budgetLines() != null) {
            for (ProjectDtos.BudgetLineRequest line : request.budgetLines()) {
                ProjectBudgetLine budgetLine = new ProjectBudgetLine();
                budgetLine.setCategory(line.category());
                budgetLine.setLabel(line.label());
                budgetLine.setPlannedAmount(Money.round(Money.nz(line.plannedAmount())));
                project.addBudgetLine(budgetLine);
            }
        }
        projectRepository.save(project);
        auditService.log("CHANTIER_CREE", "Project", project.getId(),
                project.getCode() + " / budget " + project.budgetTotal());
        return toDto(project);
    }

    @Transactional
    public ProjectDtos.ProjectDto update(Long id, ProjectDtos.UpdateProjectRequest request) {
        Project project = requireProject(id);
        project.setName(request.name());
        project.setClient(resolveClient(request.clientId()));
        project.setLocation(request.location());
        project.setManagerName(request.managerName());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        project.setDescription(request.description());
        project.setStatus(request.status());
        projectRepository.save(project);
        auditService.log("CHANTIER_MODIFIE", "Project", project.getId(),
                project.getCode() + " -> " + project.getStatus());
        return toDto(project);
    }

    @Transactional
    public ProjectDtos.ProjectDto addBudgetLine(Long id, ProjectDtos.BudgetLineRequest request) {
        Project project = requireProject(id);
        ProjectBudgetLine line = new ProjectBudgetLine();
        line.setCategory(request.category());
        line.setLabel(request.label());
        line.setPlannedAmount(Money.round(Money.nz(request.plannedAmount())));
        project.addBudgetLine(line);
        projectRepository.save(project);
        auditService.log("BUDGET_CHANTIER_AJOUTE", "Project", project.getId(),
                request.category() + " / " + request.plannedAmount());
        return toDto(project);
    }

    @Transactional
    public ProjectDtos.ProjectDto addCost(Long id, ProjectDtos.CostRequest request) {
        Project project = requireProject(id);
        ProjectCost cost = new ProjectCost();
        cost.setProject(project);
        cost.setCategory(request.category());
        cost.setLabel(request.label());
        cost.setAmount(Money.positive(request.amount(), "montant"));
        cost.setCostDate(request.costDate() == null ? LocalDate.now() : request.costDate());
        cost.setReference(request.reference());
        cost.setOrigin("MANUEL");
        if (request.supplierId() != null) {
            Party supplier = partyRepository.findById(request.supplierId())
                    .orElseThrow(() -> ApiException.notFound("Fournisseur introuvable : " + request.supplierId()));
            cost.setSupplier(supplier);
        }
        costRepository.save(cost);
        auditService.log("COUT_CHANTIER_AJOUTE", "Project", project.getId(),
                cost.getCategory() + " / " + cost.getAmount());
        return toDto(project);
    }

    /** CHA-04 : l'avancement est historise, jamais ecrase. */
    @Transactional
    public ProjectDtos.ProjectDto addProgress(Long id, ProjectDtos.ProgressRequest request) {
        Project project = requireProject(id);
        ProjectProgress progress = new ProjectProgress();
        progress.setProject(project);
        progress.setProgressPercent(request.progressPercent());
        progress.setNote(request.note());
        progress.setReportedOn(request.reportedOn() == null ? LocalDate.now() : request.reportedOn());
        progress.setReportedBy(SecurityUtils.currentUsername());
        progressRepository.save(progress);
        project.setProgressPercent(request.progressPercent());
        if (project.getStatus() == ProjectStatus.PLANIFIE
                && request.progressPercent().signum() > 0) {
            project.setStatus(ProjectStatus.EN_COURS);
        }
        projectRepository.save(project);
        auditService.log("AVANCEMENT_CHANTIER", "Project", project.getId(),
                request.progressPercent() + "%");
        return toDto(project);
    }

    @Transactional
    public ProjectDtos.ProjectDto assign(Long id, ProjectDtos.AssignRequest request) {
        Project project = requireProject(id);
        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> ApiException.notFound("Employe introuvable : " + request.employeeId()));
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("La date de fin d'affectation precede la date de debut.");
        }
        EmployeeAssignment assignment = new EmployeeAssignment();
        assignment.setProject(project);
        assignment.setEmployee(employee);
        assignment.setRoleLabel(request.roleLabel());
        assignment.setStartDate(request.startDate());
        assignment.setEndDate(request.endDate());
        assignmentRepository.save(assignment);
        auditService.log("AFFECTATION_CHANTIER", "Project", project.getId(),
                employee.getFullName() + " / " + request.roleLabel());
        return toDto(project);
    }

    @Transactional(readOnly = true)
    public BigDecimal revenue(Project project) {
        return Money.round(Money.nz(documentRepository.sumByProject(project.getId(),
                DocumentType.FACTURE, DocumentStatus.CANCELLED)));
    }

    @Transactional(readOnly = true)
    public BigDecimal realCost(Project project) {
        BigDecimal direct = Money.nz(costRepository.sumByProject(project.getId()));
        BigDecimal labor = Money.nz(interventionRepository.sumLaborByProject(project.getId()));
        BigDecimal stock = Money.nz(consumptionRepository.totalCostByProject(project.getId()));
        return Money.round(direct.add(labor).add(stock));
    }

    public ProjectDtos.ProjectSummaryDto toSummary(Project project) {
        BigDecimal budget = Money.round(project.budgetTotal());
        BigDecimal cost = realCost(project);
        BigDecimal revenue = revenue(project);
        return new ProjectDtos.ProjectSummaryDto(project.getId(), project.getCode(), project.getName(),
                project.getClient() == null ? null : project.getClient().getName(),
                project.getStatus().name(), project.getProgressPercent(), budget, cost, revenue,
                Money.round(revenue.subtract(cost)));
    }

    public ProjectDtos.ProjectDto toDto(Project project) {
        List<ProjectDtos.BudgetLineDto> budgetLines = budgetLineRepository
                .findByProjectIdOrderByCategoryAsc(project.getId()).stream()
                .map(line -> new ProjectDtos.BudgetLineDto(line.getId(), line.getCategory().name(),
                        line.getLabel(), line.getPlannedAmount()))
                .toList();
        List<ProjectDtos.CostDto> costs = costRepository.findByProjectIdOrderByCostDateDescIdDesc(project.getId())
                .stream()
                .map(cost -> new ProjectDtos.CostDto(cost.getId(), cost.getCategory().name(), cost.getLabel(),
                        cost.getAmount(), cost.getCostDate(),
                        cost.getSupplier() == null ? null : cost.getSupplier().getId(),
                        cost.getSupplier() == null ? null : cost.getSupplier().getName(),
                        cost.getOrigin(), cost.getReference()))
                .toList();
        List<ProjectDtos.ProgressDto> progress = progressRepository
                .findByProjectIdOrderByReportedOnDescIdDesc(project.getId()).stream()
                .map(item -> new ProjectDtos.ProgressDto(item.getId(), item.getProgressPercent(),
                        item.getNote(), item.getReportedOn(), item.getReportedBy()))
                .toList();
        List<ProjectDtos.AssignmentDto> assignments = assignmentRepository
                .findByProjectIdOrderByStartDateDesc(project.getId()).stream()
                .map(item -> new ProjectDtos.AssignmentDto(item.getId(), item.getEmployee().getId(),
                        item.getEmployee().getFullName(), item.getRoleLabel(), item.getStartDate(),
                        item.getEndDate()))
                .toList();
        BigDecimal revenue = revenue(project);
        BigDecimal labor = Money.round(Money.nz(interventionRepository.sumLaborByProject(project.getId())));
        BigDecimal stock = Money.round(Money.nz(consumptionRepository.totalCostByProject(project.getId())));
        BigDecimal realCost = realCost(project);
        BigDecimal margin = Money.round(revenue.subtract(realCost));
        BigDecimal marginRate = revenue.signum() == 0 ? BigDecimal.ZERO
                : margin.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, RoundingMode.HALF_UP);
        return new ProjectDtos.ProjectDto(project.getId(), project.getCode(), project.getName(),
                project.getClient() == null ? null : project.getClient().getId(),
                project.getClient() == null ? null : project.getClient().getName(),
                project.getLocation(), project.getManagerName(), project.getStartDate(),
                project.getEndDate(), project.getStatus().name(), project.getDescription(),
                project.getProgressPercent(), Money.round(project.budgetTotal()), realCost, revenue,
                margin, marginRate, labor, stock, budgetLines, costs, progress, assignments);
    }

    /** Utilise par le tableau de bord : tous les chantiers non archives. */
    @Transactional(readOnly = true)
    public List<Project> activeProjects() {
        return projectRepository.findByStatusIn(List.of(ProjectStatus.PLANIFIE, ProjectStatus.EN_COURS,
                ProjectStatus.SUSPENDU));
    }

    private Party resolveClient(Long clientId) {
        if (clientId == null) {
            return null;
        }
        Party party = partyRepository.findById(clientId)
                .orElseThrow(() -> ApiException.notFound("Client introuvable : " + clientId));
        if (party.getType() != cm.renova.gestion.domain.enums.PartyType.CLIENT) {
            throw ApiException.badRequest("Le tiers " + party.getName() + " n'est pas un client.");
        }
        return party;
    }

    public List<CostCategory> categories() {
        return List.of(CostCategory.values());
    }
}
