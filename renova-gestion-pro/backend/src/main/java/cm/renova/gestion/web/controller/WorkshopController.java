package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.InterventionStatus;
import cm.renova.gestion.service.InterventionService;
import cm.renova.gestion.service.ProductionService;
import cm.renova.gestion.web.dto.WorkshopDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workshop")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DIRECTION','CHEF_CHANTIER','ATELIER','COMMERCIAL')")
public class WorkshopController {

    private final InterventionService interventionService;
    private final ProductionService productionService;

    @GetMapping("/interventions")
    public List<WorkshopDtos.InterventionDto> interventions(
            @RequestParam(required = false) InterventionStatus status) {
        return interventionService.list(status);
    }

    @GetMapping("/interventions/{id}")
    public WorkshopDtos.InterventionDto intervention(@PathVariable Long id) {
        return interventionService.get(id);
    }

    @PostMapping("/interventions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.InterventionDto createIntervention(
            @Valid @RequestBody WorkshopDtos.CreateInterventionRequest request) {
        return interventionService.create(request);
    }

    @PostMapping("/interventions/{id}/consumptions")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.InterventionDto addConsumption(@PathVariable Long id,
                                                       @Valid @RequestBody WorkshopDtos.ConsumptionRequest request) {
        return interventionService.addConsumption(id, request);
    }

    @PostMapping("/interventions/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.InterventionDto changeStatus(@PathVariable Long id,
                                                     @Valid @RequestBody WorkshopDtos.InterventionStatusRequest request) {
        return interventionService.changeStatus(id, request);
    }

    /** PRE-03 : validation unique qui deduit le stock. */
    @PostMapping("/interventions/{id}/validate")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.InterventionDto validateIntervention(@PathVariable Long id) {
        return interventionService.validate(id);
    }

    @PostMapping("/interventions/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.InterventionDto cancelIntervention(@PathVariable Long id,
                                                           @RequestBody(required = false) java.util.Map<String, String> body) {
        return interventionService.cancel(id, body == null ? null : body.get("reason"));
    }

    @GetMapping("/production")
    public List<WorkshopDtos.ProductionOrderDto> production(@RequestParam(required = false) String status) {
        return productionService.list(status);
    }

    @GetMapping("/production/queue")
    public List<WorkshopDtos.ProductionOrderDto> queue() {
        return productionService.queue();
    }

    @PostMapping("/production")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.ProductionOrderDto createOrder(
            @Valid @RequestBody WorkshopDtos.CreateProductionOrderRequest request) {
        return productionService.create(request);
    }

    @PostMapping("/production/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','ATELIER')")
    public WorkshopDtos.ProductionOrderDto changeProductionStatus(@PathVariable Long id,
                                                                  @Valid @RequestBody WorkshopDtos.ProductionStatusRequest request) {
        return productionService.changeStatus(id, request);
    }
}
