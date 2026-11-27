package cm.batikinvest.group.web;

import cm.batikinvest.group.common.PageResponse;
import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.TransmissionType;
import cm.batikinvest.group.service.CatalogService;
import cm.batikinvest.group.web.dto.CatalogDtos;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicCatalogController {

    private final CatalogService catalog;

    public PublicCatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/services")
    public List<CatalogDtos.ServiceDto> services() {
        return catalog.listServices();
    }

    @GetMapping("/services/{slug}")
    public CatalogDtos.ServiceDto service(@PathVariable String slug) {
        return catalog.service(slug);
    }

    @GetMapping("/vehicles/sale")
    public PageResponse<CatalogDtos.SaleSummary> saleOffers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) FuelType fuel,
            @RequestParam(required = false) TransmissionType transmission,
            @RequestParam(required = false) Integer yearMin,
            @RequestParam(required = false) Integer yearMax,
            @RequestParam(required = false) BigDecimal priceMin,
            @RequestParam(required = false) BigDecimal priceMax,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return catalog.searchSaleOffers(q, brand, fuel, transmission, yearMin, yearMax, priceMin, priceMax,
                page, size);
    }

    @GetMapping("/vehicles/sale/{id}")
    public CatalogDtos.SaleDetail saleDetail(@PathVariable Long id) {
        return catalog.saleDetail(id);
    }

    @GetMapping("/vehicles/rental")
    public List<CatalogDtos.RentalSummary> rentalOffers() {
        return catalog.listRentalOffers();
    }

    @GetMapping("/vehicles/rental/{id}")
    public CatalogDtos.RentalDetail rentalDetail(@PathVariable Long id) {
        return catalog.rentalDetail(id);
    }

    @GetMapping("/vehicles/rental/{id}/availability")
    public CatalogDtos.AvailabilityResponse availability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endAt) {
        return catalog.checkAvailability(id, startAt, endAt);
    }
}
