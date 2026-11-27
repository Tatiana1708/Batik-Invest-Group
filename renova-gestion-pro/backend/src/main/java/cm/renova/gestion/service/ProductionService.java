package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.ProductionOrder;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.enums.ProductionStatus;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.ProductionOrderRepository;
import cm.renova.gestion.web.dto.WorkshopDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** PRD-02/03/04 : file d'attente priorisee et suivi du statut de fabrication. */
@Service
@RequiredArgsConstructor
public class ProductionService {

    private static final Map<ProductionStatus, Set<ProductionStatus>> TRANSITIONS = Map.of(
            ProductionStatus.CREE, Set.of(ProductionStatus.EN_FILE),
            ProductionStatus.EN_FILE, Set.of(ProductionStatus.EN_PRODUCTION, ProductionStatus.CREE),
            ProductionStatus.EN_PRODUCTION, Set.of(ProductionStatus.CONTROLE),
            ProductionStatus.CONTROLE, Set.of(ProductionStatus.TERMINE, ProductionStatus.EN_PRODUCTION),
            ProductionStatus.TERMINE, Set.of(ProductionStatus.LIVRE),
            ProductionStatus.LIVRE, Set.of());

    private final ProductionOrderRepository repository;
    private final PartyRepository partyRepository;
    private final ProjectService projectService;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<WorkshopDtos.ProductionOrderDto> list(String status) {
        List<ProductionOrder> orders;
        if (status == null || status.isBlank()) {
            orders = repository.findAllByOrderByTargetDateAscIdAsc();
        } else {
            orders = repository.findByStatusOrderByPriorityDescTargetDateAsc(parse(status));
        }
        return orders.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkshopDtos.ProductionOrderDto> queue() {
        return repository.findByStatusInOrderByPriorityDescTargetDateAsc(
                        List.of(ProductionStatus.CREE, ProductionStatus.EN_FILE,
                                ProductionStatus.EN_PRODUCTION, ProductionStatus.CONTROLE))
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public WorkshopDtos.ProductionOrderDto create(WorkshopDtos.CreateProductionOrderRequest request) {
        ProductionOrder order = new ProductionOrder();
        order.setReference(numberingService.nextReference("PRD", LocalDate.now().getYear(),
                candidate -> repository.findByReference(candidate).isPresent()));
        order.setDescription(request.description());
        order.setMaterial(request.material());
        order.setQuantity(Money.nz(request.quantity() == null ? java.math.BigDecimal.ONE : request.quantity()));
        order.setFileName(request.fileName());
        order.setMachine(request.machine());
        order.setPriority(request.priority() == null ? 3 : request.priority());
        order.setTargetDate(request.targetDate());
        order.setNote(request.note());
        order.setStatus(ProductionStatus.CREE);
        if (request.clientId() != null) {
            order.setClient(partyRepository.findById(request.clientId())
                    .orElseThrow(() -> ApiException.notFound("Client introuvable : " + request.clientId())));
        }
        if (request.projectId() != null) {
            Project project = projectService.requireProject(request.projectId());
            order.setProject(project);
            if (order.getClient() == null) {
                order.setClient(project.getClient());
            }
        }
        repository.save(order);
        auditService.log("ORDRE_PRODUCTION_CREE", "ProductionOrder", order.getId(),
                order.getReference() + " / " + order.getMachine());
        return toDto(order);
    }

    @Transactional
    public WorkshopDtos.ProductionOrderDto changeStatus(Long id, WorkshopDtos.ProductionStatusRequest request) {
        ProductionOrder order = repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Ordre de production introuvable : " + id));
        if (request.status() != order.getStatus()) {
            Set<ProductionStatus> allowed = TRANSITIONS.getOrDefault(order.getStatus(), Set.of());
            if (!allowed.contains(request.status())) {
                throw ApiException.conflict("Transition " + order.getStatus() + " -> "
                        + request.status() + " non autorisee.");
            }
        }
        order.setStatus(request.status());
        if (request.operatorName() != null) {
            order.setOperatorName(request.operatorName());
        }
        if (request.machineMinutes() != null) {
            order.setMachineMinutes(request.machineMinutes());
        }
        if (request.note() != null) {
            order.setNote(request.note());
        }
        if (request.status() == ProductionStatus.EN_PRODUCTION && order.getStartedAt() == null) {
            order.setStartedAt(Instant.now());
        }
        if (request.status() == ProductionStatus.TERMINE) {
            order.setFinishedAt(Instant.now());
        }
        repository.save(order);
        auditService.log("ORDRE_PRODUCTION_STATUT", "ProductionOrder", order.getId(),
                order.getStatus().name());
        return toDto(order);
    }

    private ProductionStatus parse(String status) {
        try {
            return ProductionStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("Statut de production inconnu : " + status);
        }
    }

    public WorkshopDtos.ProductionOrderDto toDto(ProductionOrder order) {
        return new WorkshopDtos.ProductionOrderDto(order.getId(), order.getReference(),
                order.getClient() == null ? null : order.getClient().getId(),
                order.getClient() == null ? null : order.getClient().getName(),
                order.getProject() == null ? null : order.getProject().getId(),
                order.getProject() == null ? null : order.getProject().getCode(),
                order.getDescription(), order.getMaterial(), order.getQuantity(), order.getFileName(),
                order.getMachine().name(), order.getPriority(), order.getStatus().name(),
                order.getOperatorName(), order.getTargetDate(), order.getMachineMinutes(),
                order.getStartedAt(), order.getFinishedAt(), order.getNote());
    }
}
