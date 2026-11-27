package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.service.CatalogAdminService;
import cm.batikinvest.group.web.dto.AdminDtos;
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
@RequestMapping("/api/admin/vehicles")
@PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT','RENTAL_MANAGER','READONLY')")
public class AdminVehicleController {

    private final CatalogAdminService catalog;

    public AdminVehicleController(CatalogAdminService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<AdminDtos.AdminVehicle> list() {
        return catalog.listVehicles();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT','RENTAL_MANAGER')")
    public AdminDtos.AdminVehicle create(@Valid @RequestBody AdminDtos.VehicleRequest body) {
        return catalog.createVehicle(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT','RENTAL_MANAGER')")
    public AdminDtos.AdminVehicle update(@PathVariable Long id,
                                         @Valid @RequestBody AdminDtos.VehicleRequest body) {
        return catalog.updateVehicle(id, body);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT','RENTAL_MANAGER')")
    public AdminDtos.AdminVehicle updateStatus(@PathVariable Long id,
                                               @Valid @RequestBody AdminDtos.VehicleStatusRequest body) {
        return catalog.updateVehicleStatus(id, body.status());
    }

    @PutMapping("/{id}/sale-offer")
    @PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT')")
    public AdminDtos.SaleOfferAdmin saveSaleOffer(@PathVariable Long id,
                                                  @Valid @RequestBody AdminDtos.SaleOfferRequest body) {
        return catalog.upsertSaleOffer(id, body);
    }

    @PatchMapping("/{id}/sale-offer/publication")
    @PreAuthorize("hasAnyRole('ADMIN','SALES_AGENT')")
    public AdminDtos.SaleOfferAdmin publishSaleOffer(@PathVariable Long id,
                                                     @RequestBody AdminDtos.PublicationRequest body) {
        return catalog.publishSaleOffer(id, body.published());
    }

    @PutMapping("/{id}/rental-offer")
    @PreAuthorize("hasAnyRole('ADMIN','RENTAL_MANAGER')")
    public AdminDtos.RentalOfferAdmin saveRentalOffer(@PathVariable Long id,
                                                      @Valid @RequestBody AdminDtos.RentalOfferRequest body) {
        return catalog.upsertRentalOffer(id, body);
    }

    @PatchMapping("/{id}/rental-offer/publication")
    @PreAuthorize("hasAnyRole('ADMIN','RENTAL_MANAGER')")
    public AdminDtos.RentalOfferAdmin publishRentalOffer(@PathVariable Long id,
                                                         @RequestBody AdminDtos.PublicationRequest body) {
        return catalog.publishRentalOffer(id, body.published());
    }
}
