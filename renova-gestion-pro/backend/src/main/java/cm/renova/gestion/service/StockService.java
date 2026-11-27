package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.common.SecurityUtils;
import cm.renova.gestion.config.AppProperties;
import cm.renova.gestion.domain.Article;
import cm.renova.gestion.domain.StockMovement;
import cm.renova.gestion.domain.enums.StockMovementType;
import cm.renova.gestion.repository.ArticleRepository;
import cm.renova.gestion.repository.StockMovementRepository;
import cm.renova.gestion.web.dto.CatalogDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** STK-01 a STK-07 : stock derive des mouvements valides, jamais d'un compteur modifiable. */
@Service
@RequiredArgsConstructor
public class StockService {

    private final ArticleRepository articleRepository;
    private final StockMovementRepository movementRepository;
    private final AppProperties properties;
    private final AuditService auditService;
    private final NumberingService numberingService;

    @Transactional(readOnly = true)
    public List<CatalogDtos.ArticleDto> listArticles(String search) {
        List<Article> articles = (search == null || search.isBlank())
                ? articleRepository.findAllByOrderByNameAsc()
                : articleRepository.findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(search, search);
        return articles.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Article requireArticle(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Article introuvable : " + id));
    }

    @Transactional
    public CatalogDtos.ArticleDto createArticle(CatalogDtos.SaveArticleRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? numberingService.nextReference("ART", LocalDate.now().getYear(),
                        candidate -> articleRepository.existsByCodeIgnoreCase(candidate))
                : request.code().trim();
        if (articleRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Le code article " + code + " existe deja.");
        }
        Article article = new Article();
        article.setCode(code);
        apply(article, request);
        articleRepository.save(article);
        auditService.log("ARTICLE_CREE", "Article", article.getId(), article.displayName());
        return toDto(article);
    }

    @Transactional
    public CatalogDtos.ArticleDto updateArticle(Long id, CatalogDtos.SaveArticleRequest request) {
        Article article = requireArticle(id);
        if (request.code() != null && !request.code().isBlank()
                && !request.code().equalsIgnoreCase(article.getCode())) {
            if (articleRepository.existsByCodeIgnoreCase(request.code())) {
                throw ApiException.conflict("Le code article " + request.code() + " existe deja.");
            }
            article.setCode(request.code().trim());
        }
        apply(article, request);
        articleRepository.save(article);
        auditService.log("ARTICLE_MODIFIE", "Article", article.getId(), article.displayName());
        return toDto(article);
    }

    private void apply(Article article, CatalogDtos.SaveArticleRequest request) {
        article.setName(request.name());
        article.setDescription(request.description());
        article.setCategory(request.category());
        if (request.unit() != null && !request.unit().isBlank()) {
            article.setUnit(request.unit().toUpperCase());
        }
        article.setPurchasePrice(Money.round(Money.nz(request.purchasePrice())));
        article.setSalePrice(Money.round(Money.nz(request.salePrice())));
        article.setVatRate(Money.nz(request.vatRate()));
        article.setMinStock(Money.nz(request.minStock()));
        if (request.active() != null) {
            article.setActive(request.active());
        }
    }

    @Transactional(readOnly = true)
    public BigDecimal balance(Long articleId) {
        return Money.round(Money.nz(movementRepository.balance(articleId)));
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.StockLevelDto> levels(boolean onlyLow) {
        return articleRepository.findAllByOrderByNameAsc().stream()
                .map(article -> {
                    BigDecimal quantity = balance(article.getId());
                    boolean low = article.isActive() && quantity.compareTo(article.getMinStock()) <= 0;
                    return new CatalogDtos.StockLevelDto(toDto(article), quantity, article.getMinStock(), low);
                })
                .filter(level -> !onlyLow || level.low())
                .sorted(Comparator.comparing(level -> level.article().name()))
                .toList();
    }

    @Transactional
    public CatalogDtos.StockMovementDto registerMovement(Long articleId, StockMovementType type,
                                                         BigDecimal quantity, BigDecimal unitCost,
                                                         String reason, String reference,
                                                         LocalDate date, String sourceDocument) {
        Article article = requireArticle(articleId);
        BigDecimal absolute = Money.nz(quantity);
        if (absolute.signum() <= 0) {
            throw ApiException.badRequest("La quantite du mouvement doit etre positive.");
        }
        BigDecimal signed = type == StockMovementType.SORTIE ? absolute.negate() : absolute;
        if (type == StockMovementType.SORTIE && (reason == null || reason.isBlank())) {
            throw ApiException.badRequest("STK-03 : le motif est obligatoire pour une sortie de stock.");
        }
        return toDto(record(article, signed, type, unitCost, reason, reference, date, sourceDocument));
    }

    /** Point d'entree interne unique : garantit la politique de stock negatif (STK-03). */
    @Transactional
    public StockMovement record(Article article, BigDecimal signedQuantity, StockMovementType type,
                                BigDecimal unitCost, String reason, String reference, LocalDate date,
                                String sourceDocument) {
        BigDecimal current = Money.nz(movementRepository.balance(article.getId()));
        BigDecimal next = current.add(signedQuantity);
        if (next.signum() < 0 && !properties.stock().allowNegative()) {
            throw ApiException.badRequest("Stock insuffisant pour " + article.displayName()
                    + " : disponible " + current.stripTrailingZeros().toPlainString()
                    + ", demande " + signedQuantity.abs().stripTrailingZeros().toPlainString() + ".");
        }
        StockMovement movement = new StockMovement();
        movement.setArticle(article);
        movement.setType(type);
        movement.setQuantity(signedQuantity);
        movement.setUnitCost(Money.round(unitCost == null ? article.getPurchasePrice() : unitCost));
        movement.setReason(reason);
        movement.setReference(reference);
        movement.setMovementDate(date == null ? LocalDate.now() : date);
        movement.setSourceDocument(sourceDocument);
        movementRepository.save(movement);
        return movement;
    }

    @Transactional
    public CatalogDtos.InventoryResultDto inventory(CatalogDtos.InventoryRequest request) {
        Article article = requireArticle(request.articleId());
        BigDecimal before = balance(article.getId());
        BigDecimal counted = Money.nz(request.countedQuantity());
        BigDecimal delta = counted.subtract(before);
        if (delta.signum() == 0) {
            throw ApiException.badRequest("Le comptage physique correspond au stock theorique : aucun ecart a enregistrer.");
        }
        StockMovement movement = record(article, delta, StockMovementType.AJUSTEMENT,
                article.getPurchasePrice(), "Inventaire : " + request.reason(), "INV", LocalDate.now(), null);
        auditService.log("INVENTAIRE_VALIDE", "Article", article.getId(),
                "Theorique " + before + " -> compte " + counted + " (ecart " + delta + ")");
        return new CatalogDtos.InventoryResultDto(toDto(movement), before, counted);
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.StockMovementDto> movements(Long articleId, LocalDate from, LocalDate to) {
        List<StockMovement> movements;
        if (articleId != null) {
            movements = movementRepository.findByArticleIdOrderByMovementDateDescIdDesc(articleId);
        } else if (from != null && to != null) {
            movements = movementRepository.findByMovementDateBetweenOrderByMovementDateAsc(from, to);
        } else {
            movements = movementRepository.findTop100ByOrderByCreatedAtDescIdDesc();
        }
        return movements.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.ArticleDto toDto(Article article) {
        BigDecimal quantity = balance(article.getId());
        return new CatalogDtos.ArticleDto(article.getId(), article.getCode(), article.getName(),
                article.getDescription(), article.getCategory(), article.getUnit(),
                article.getPurchasePrice(), article.getSalePrice(), article.getVatRate(),
                article.getMinStock(), article.isActive(), quantity,
                article.isActive() && quantity.compareTo(article.getMinStock()) <= 0);
    }

    public CatalogDtos.StockMovementDto toDto(StockMovement movement) {
        Article article = movement.getArticle();
        return new CatalogDtos.StockMovementDto(movement.getId(), article.getId(), article.getCode(),
                article.getName(), movement.getType().name(), movement.getQuantity(),
                movement.getUnitCost(), movement.getReason(), movement.getReference(),
                movement.getSourceDocument(), movement.getMovementDate(), movement.getCreatedBy(),
                movement.getCreatedAt());
    }

    /** Cout valorise d'une quantite sortie, utile aux chantiers et prestations. */
    public BigDecimal valuation(Article article, BigDecimal quantity) {
        BigDecimal unit = article.getPurchasePrice() == null ? BigDecimal.ZERO : article.getPurchasePrice();
        return Money.round(unit.multiply(Money.nz(quantity)));
    }
}
