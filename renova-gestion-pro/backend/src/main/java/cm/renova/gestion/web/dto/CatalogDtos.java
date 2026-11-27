package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.domain.enums.StockMovementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record PartyDto(Long id, String code, String type, String name, String phone, String email,
                           String address, String taxId, BigDecimal creditLimit, boolean active,
                           String notes, BigDecimal outstanding, BigDecimal revenue) {
    }

    public record SavePartyRequest(@Size(max = 30) String code,
                                   @NotNull PartyType type,
                                   @NotBlank @Size(max = 160) String name,
                                   @Size(max = 40) String phone,
                                   @Size(max = 140) String email,
                                   @Size(max = 240) String address,
                                   @Size(max = 60) String taxId,
                                   @PositiveOrZero BigDecimal creditLimit,
                                   Boolean active,
                                   @Size(max = 500) String notes) {
    }

    public record PartyDocumentDto(Long id, String type, String number, LocalDate issueDate,
                                   String status, BigDecimal total, BigDecimal paid, BigDecimal balance) {
    }

    public record PartyHistoryDto(PartyDto party, List<PartyDocumentDto> documents, BigDecimal outstanding) {
    }

    public record ArticleDto(Long id, String code, String name, String description, String category,
                             String unit, BigDecimal purchasePrice, BigDecimal salePrice,
                             BigDecimal vatRate, BigDecimal minStock, boolean active,
                             BigDecimal stock, boolean lowStock) {
    }

    public record SaveArticleRequest(@Size(max = 40) String code,
                                     @NotBlank @Size(max = 160) String name,
                                     @Size(max = 600) String description,
                                     @Size(max = 60) String category,
                                     @Size(max = 20) String unit,
                                     @PositiveOrZero BigDecimal purchasePrice,
                                     @NotNull @PositiveOrZero BigDecimal salePrice,
                                     @PositiveOrZero BigDecimal vatRate,
                                     @PositiveOrZero BigDecimal minStock,
                                     Boolean active) {
    }

    public record StockLevelDto(ArticleDto article, BigDecimal quantity, BigDecimal threshold,
                                boolean low) {
    }

    public record StockMovementDto(Long id, Long articleId, String articleCode, String articleName,
                                   String type, BigDecimal quantity, BigDecimal unitCost, String reason,
                                   String reference, String sourceDocument, LocalDate movementDate,
                                   String createdBy, Instant createdAt) {
    }

    public record MovementRequest(@NotNull Long articleId,
                                  @NotNull StockMovementType type,
                                  @NotNull @Positive BigDecimal quantity,
                                  @PositiveOrZero BigDecimal unitCost,
                                  @Size(max = 240) String reason,
                                  @Size(max = 80) String reference,
                                  LocalDate movementDate) {
    }

    public record InventoryRequest(@NotNull Long articleId,
                                   @NotNull @PositiveOrZero BigDecimal countedQuantity,
                                   @NotBlank @Size(max = 240) String reason) {
    }

    public record InventoryResultDto(StockMovementDto movement, BigDecimal before, BigDecimal after) {
    }
}
