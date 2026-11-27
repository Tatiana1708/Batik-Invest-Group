package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.StockMovementType;
import cm.renova.gestion.service.StockService;
import cm.renova.gestion.web.dto.CatalogDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final StockService stockService;

    @GetMapping("/articles")
    public List<CatalogDtos.ArticleDto> articles(@RequestParam(required = false) String search) {
        return stockService.listArticles(search);
    }

    @PostMapping("/articles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ATELIER','CHEF_CHANTIER','COMMERCIAL')")
    public CatalogDtos.ArticleDto createArticle(@Valid @RequestBody CatalogDtos.SaveArticleRequest request) {
        return stockService.createArticle(request);
    }

    @PutMapping("/articles/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ATELIER','CHEF_CHANTIER','COMMERCIAL')")
    public CatalogDtos.ArticleDto updateArticle(@PathVariable Long id,
                                                @Valid @RequestBody CatalogDtos.SaveArticleRequest request) {
        return stockService.updateArticle(id, request);
    }

    @GetMapping("/stock/levels")
    public List<CatalogDtos.StockLevelDto> levels(@RequestParam(defaultValue = "false") boolean lowOnly) {
        return stockService.levels(lowOnly);
    }

    @GetMapping("/stock/movements")
    public List<CatalogDtos.StockMovementDto> movements(
            @RequestParam(required = false) Long articleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return stockService.movements(articleId, from, to);
    }

    /** STK-02 : entree, sortie ou ajustement manuel. */
    @PostMapping("/stock/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ATELIER','CHEF_CHANTIER','COMMERCIAL')")
    public CatalogDtos.StockMovementDto movement(@Valid @RequestBody CatalogDtos.MovementRequest request) {
        StockMovementType type = request.type();
        return stockService.registerMovement(request.articleId(), type, request.quantity(),
                request.unitCost(), request.reason(), request.reference(), request.movementDate(), null);
    }

    /** STK-04 : inventaire physique, l'ecart est enregistre comme ajustement. */
    @PostMapping("/stock/inventory")
    @PreAuthorize("hasAnyRole('ADMIN','ATELIER','CHEF_CHANTIER','COMMERCIAL')")
    public CatalogDtos.InventoryResultDto inventory(@Valid @RequestBody CatalogDtos.InventoryRequest request) {
        return stockService.inventory(request);
    }
}
