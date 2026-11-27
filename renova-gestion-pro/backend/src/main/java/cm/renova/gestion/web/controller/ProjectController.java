package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.ProjectStatus;
import cm.renova.gestion.service.ProjectService;
import cm.renova.gestion.web.dto.ProjectDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    public List<ProjectDtos.ProjectSummaryDto> list(@RequestParam(required = false) ProjectStatus status) {
        return projectService.list(status);
    }

    @GetMapping("/{id}")
    public ProjectDtos.ProjectDto get(@PathVariable Long id) {
        return projectService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','DIRECTION')")
    public ProjectDtos.ProjectDto create(@Valid @RequestBody ProjectDtos.CreateProjectRequest request) {
        return projectService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','DIRECTION')")
    public ProjectDtos.ProjectDto update(@PathVariable Long id,
                                         @Valid @RequestBody ProjectDtos.UpdateProjectRequest request) {
        return projectService.update(id, request);
    }

    @PostMapping("/{id}/budget-lines")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','DIRECTION')")
    public ProjectDtos.ProjectDto addBudgetLine(@PathVariable Long id,
                                                @Valid @RequestBody ProjectDtos.BudgetLineRequest request) {
        return projectService.addBudgetLine(id, request);
    }

    @PostMapping("/{id}/costs")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','COMPTABLE','DIRECTION')")
    public ProjectDtos.ProjectDto addCost(@PathVariable Long id,
                                          @Valid @RequestBody ProjectDtos.CostRequest request) {
        return projectService.addCost(id, request);
    }

    @PostMapping("/{id}/progress")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','DIRECTION')")
    public ProjectDtos.ProjectDto addProgress(@PathVariable Long id,
                                              @Valid @RequestBody ProjectDtos.ProgressRequest request) {
        return projectService.addProgress(id, request);
    }

    @PostMapping("/{id}/assignments")
    @PreAuthorize("hasAnyRole('ADMIN','CHEF_CHANTIER','DIRECTION','RH')")
    public ProjectDtos.ProjectDto assign(@PathVariable Long id,
                                         @Valid @RequestBody ProjectDtos.AssignRequest request) {
        return projectService.assign(id, request);
    }
}
