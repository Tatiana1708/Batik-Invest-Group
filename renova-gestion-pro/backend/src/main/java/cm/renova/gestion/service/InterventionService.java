package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.Article;
import cm.renova.gestion.domain.Intervention;
import cm.renova.gestion.domain.InterventionConsumption;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.StockMovement;
import cm.renova.gestion.domain.enums.InterventionStatus;
import cm.renova.gestion.domain.enums.StockMovementType;
import cm.renova.gestion.repository.InterventionConsumptionRepository;
import cm.renova.gestion.repository.InterventionRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.web.dto.WorkshopDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PRE-01 a PRE-04 : la consommation de produits est saisie sur la fiche puis
 * deduite du stock une seule fois, a la validation de la prestation.
 */
@Service
@RequiredArgsConstructor
public class InterventionService {

    private static final Map<InterventionStatus, Set<InterventionStatus>> TRANSITIONS = Map.of(
            InterventionStatus.A_PLANIFIER, Set.of(InterventionStatus.PLANIFIEE, InterventionStatus.ANNULEE),
            InterventionStatus.PLANIFIEE, Set.of(InterventionStatus.EN_COURS, InterventionStatus.ANNULEE),
            InterventionStatus.EN_COURS, Set.of(InterventionStatus.TERMINEE, InterventionStatus.ANNULEE),
            InterventionStatus.TERMINEE, Set.of(InterventionStatus.CONTROLEE),
            InterventionStatus.CONTROLEE, Set.of(),
            InterventionStatus.ANNULEE, Set.of());

    private final InterventionRepository repository;
    private final InterventionConsumptionRepository consumptionRepository;
    private final PartyRepository partyRepository;
    private final ProjectService projectService;
    private final StockService stockService;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<WorkshopDtos.InterventionDto> list(InterventionStatus status) {
        List<Intervention> interventions = status == null ? repository.findAllByOrderByPlannedDateDescIdDesc()
                : repository.findByStatus(status);
        return interventions.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public WorkshopDtos.InterventionDto get(Long id) {
        return toDto(require(id));
    }

    private Intervention require(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Prestation introuvable : " + id));
    }

    @Transactional
    public WorkshopDtos.InterventionDto create(WorkshopDtos.CreateInterventionRequest request) {
        if (request.projectId() == null && request.clientId() == null) {
            throw ApiException.badRequest("Une prestation doit etre rattachee a un chantier ou a un client.");
        }
        Intervention intervention = new Intervention();
        intervention.setCode(numberingService.nextReference("PRE", LocalDate.now().getYear(),
                candidate -> repository.existsByCodeIgnoreCase(candidate)));
        intervention.setType(request.type());
        if (request.projectId() != null) {
            Project project = projectService.requireProject(request.projectId());
            intervention.setProject(project);
            intervention.setClient(project.getClient());
        }
        if (request.clientId() != null) {
            intervention.setClient(partyRepository.findById(request.clientId())
                    .orElseThrow(() -> ApiException.notFound("Client introuvable : " + request.clientId())));
        }
        intervention.setDescription(request.description());
        intervention.setArea(Money.nz(request.area()));
        intervention.setQuantity(Money.nz(request.quantity()));
        if (request.unit() != null && !request.unit().isBlank()) {
            intervention.setUnit(request.unit().toUpperCase());
        }
        intervention.setLaborCost(Money.round(Money.nz(request.laborCost())));
        intervention.setBilledAmount(Money.round(Money.nz(request.billedAmount())));
        intervention.setTeam(request.team());
        intervention.setPlannedDate(request.plannedDate());
        intervention.setNote(request.note());
        intervention.setStatus(InterventionStatus.A_PLANIFIER);
        repository.save(intervention);
        auditService.log("PRESTATION_CREEE", "Intervention", intervention.getId(),
                intervention.getCode() + " / " + intervention.getType());
        return toDto(intervention);
    }

    @Transactional
    public WorkshopDtos.InterventionDto addConsumption(Long id, WorkshopDtos.ConsumptionRequest request) {
        Intervention intervention = require(id);
        if (intervention.getStatus() != InterventionStatus.A_PLANIFIER
                && intervention.getStatus() != InterventionStatus.PLANIFIEE) {
            throw ApiException.conflict("La consommation ne peut etre saisie que sur une prestation non demarree.");
        }
        Article article = stockService.requireArticle(request.articleId());
        InterventionConsumption consumption = new InterventionConsumption();
        consumption.setArticle(article);
        consumption.setQuantity(Money.nz(request.quantity()));
        consumption.setUnitCost(Money.round(request.unitCost() == null
                ? Money.nz(article.getPurchasePrice()) : request.unitCost()));
        intervention.addConsumption(consumption);
        repository.save(intervention);
        return toDto(intervention);
    }

    @Transactional
    public WorkshopDtos.InterventionDto changeStatus(Long id, WorkshopDtos.InterventionStatusRequest request) {
        Intervention intervention = require(id);
        if (request.status() == InterventionStatus.TERMINEE && intervention.getStatus() != InterventionStatus.TERMINEE) {
            return validate(intervention);
        }
        Set<InterventionStatus> allowed = TRANSITIONS.getOrDefault(intervention.getStatus(), Set.of());
        if (!allowed.contains(request.status())) {
            throw ApiException.conflict("Transition " + intervention.getStatus() + " -> "
                    + request.status() + " non autorisee.");
        }
        intervention.setStatus(request.status());
        if (request.note() != null) {
            intervention.setNote(request.note());
        }
        if (request.status() == InterventionStatus.CONTROLEE) {
            intervention.setCompletedDate(LocalDate.now());
        }
        repository.save(intervention);
        auditService.log("PRESTATION_STATUT", "Intervention", intervention.getId(),
                intervention.getStatus().name());
        return toDto(intervention);
    }

    /** PRE-03 : deduit le stock une seule fois, puis fige la fiche. */
    @Transactional
    public WorkshopDtos.InterventionDto validate(Long id) {
        return validate(require(id));
    }

    private WorkshopDtos.InterventionDto validate(Intervention intervention) {
        if (intervention.getStatus() == InterventionStatus.TERMINEE
                || intervention.getStatus() == InterventionStatus.CONTROLEE) {
            throw ApiException.conflict("Cette prestation est deja validee.");
        }
        if (intervention.getStatus() == InterventionStatus.ANNULEE) {
            throw ApiException.conflict("Une prestation annulee ne peut pas etre validee.");
        }
        for (InterventionConsumption consumption : intervention.getConsumptions()) {
            if (consumption.getStockMovement() != null) {
                continue;
            }
            StockMovement movement = stockService.record(consumption.getArticle(),
                    consumption.getQuantity().negate(), StockMovementType.SORTIE,
                    consumption.getUnitCost(), "Prestation " + intervention.getCode(),
                    intervention.getCode(), LocalDate.now(), intervention.getCode());
            consumption.setStockMovement(movement);
        }
        intervention.setStatus(InterventionStatus.TERMINEE);
        intervention.setCompletedDate(LocalDate.now());
        repository.save(intervention);
        auditService.log("PRESTATION_VALIDEE", "Intervention", intervention.getId(),
                intervention.getCode() + " / cout " + totalCost(intervention));
        return toDto(intervention);
    }

    @Transactional
    public WorkshopDtos.InterventionDto cancel(Long id, String reason) {
        Intervention intervention = require(id);
        if (intervention.getStatus() == InterventionStatus.TERMINEE
                || intervention.getStatus() == InterventionStatus.CONTROLEE) {
            throw ApiException.conflict("Une prestation validee ne peut plus etre annulee.");
        }
        intervention.setStatus(InterventionStatus.ANNULEE);
        intervention.setNote(reason);
        repository.save(intervention);
        auditService.log("PRESTATION_ANNULEE", "Intervention", intervention.getId(), reason);
        return toDto(intervention);
    }

    public BigDecimal totalCost(Intervention intervention) {
        BigDecimal material = intervention.getConsumptions().stream()
                .map(InterventionConsumption::totalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return Money.round(Money.nz(intervention.getLaborCost()).add(material));
    }

    public WorkshopDtos.InterventionDto toDto(Intervention intervention) {
        List<WorkshopDtos.ConsumptionDto> consumptions = intervention.getConsumptions().stream()
                .map(consumption -> new WorkshopDtos.ConsumptionDto(consumption.getId(),
                        consumption.getArticle().getId(), consumption.getArticle().getCode(),
                        consumption.getArticle().getName(), consumption.getQuantity(),
                        consumption.getUnitCost(), Money.round(consumption.totalCost())))
                .toList();
        BigDecimal material = consumptions.stream().map(WorkshopDtos.ConsumptionDto::totalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new WorkshopDtos.InterventionDto(intervention.getId(), intervention.getCode(),
                intervention.getType().name(),
                intervention.getProject() == null ? null : intervention.getProject().getId(),
                intervention.getProject() == null ? null : intervention.getProject().getCode(),
                intervention.getClient() == null ? null : intervention.getClient().getId(),
                intervention.getClient() == null ? null : intervention.getClient().getName(),
                intervention.getDescription(), intervention.getArea(), intervention.getQuantity(),
                intervention.getUnit(), intervention.getLaborCost(), intervention.getBilledAmount(),
                Money.round(material), totalCost(intervention), intervention.getTeam(),
                intervention.getStatus().name(), intervention.getPlannedDate(),
                intervention.getCompletedDate(), intervention.getNote(), consumptions);
    }
}
