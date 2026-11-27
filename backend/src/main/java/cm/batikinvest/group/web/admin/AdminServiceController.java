package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.service.CatalogAdminService;
import cm.batikinvest.group.web.dto.AdminDtos;
import cm.batikinvest.group.web.dto.CatalogDtos;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/services")
@PreAuthorize("hasAnyRole('ADMIN','CONTENT_EDITOR','READONLY')")
public class AdminServiceController {

    private final CatalogAdminService catalog;

    public AdminServiceController(CatalogAdminService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<CatalogDtos.ServiceDto> list() {
        return catalog.listServices();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CONTENT_EDITOR')")
    public CatalogDtos.ServiceDto create(@Valid @RequestBody AdminDtos.ServiceRequest body) {
        return catalog.createService(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CONTENT_EDITOR')")
    public CatalogDtos.ServiceDto update(@PathVariable Long id,
                                         @Valid @RequestBody AdminDtos.ServiceRequest body) {
        return catalog.updateService(id, body);
    }

    @PatchMapping("/{id}/publication")
    @PreAuthorize("hasAnyRole('ADMIN','CONTENT_EDITOR')")
    public CatalogDtos.ServiceDto publish(@PathVariable Long id,
                                          @RequestBody AdminDtos.PublicationRequest body) {
        return catalog.publishService(id, body.published());
    }
}
