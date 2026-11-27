package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record LineRequest(Long articleId,
                              @NotBlank @Size(max = 240) String designation,
                              @NotNull @Positive BigDecimal quantity,
                              @NotNull @PositiveOrZero BigDecimal unitPrice,
                              @PositiveOrZero BigDecimal discountRate,
                              @PositiveOrZero BigDecimal vatRate) {
    }

    public record CreateDocumentRequest(@NotNull DocumentType type,
                                        Long partyId,
                                        Long projectId,
                                        LocalDate issueDate,
                                        LocalDate dueDate,
                                        LocalDate validUntil,
                                        @PositiveOrZero BigDecimal discountRate,
                                        @Size(max = 1000) String notes,
                                        @Size(max = 80) String externalReference,
                                        Boolean stockImpact,
                                        @NotEmpty List<@Valid LineRequest> lines) {
    }

    public record LineDto(Long id, Long articleId, String articleCode, String designation,
                          BigDecimal quantity, BigDecimal unitPrice, BigDecimal discountRate,
                          BigDecimal vatRate, BigDecimal receivedQuantity, BigDecimal netAmount,
                          BigDecimal taxAmount, BigDecimal total) {
    }

    public record PaymentDto(Long id, String number, BigDecimal amount, String method, String reference,
                             LocalDate paidAt, Long receiptId, String receiptNumber, Long treasuryEntryId) {
    }

    public record DocumentDto(Long id, String type, String number, Long partyId, String partyName,
                              String status, LocalDate issueDate, LocalDate dueDate, LocalDate validUntil,
                              BigDecimal subtotal, BigDecimal discountRate, BigDecimal discountAmount,
                              BigDecimal taxTotal, BigDecimal total, BigDecimal paidAmount,
                              BigDecimal balanceDue, String notes, String cancelReason,
                              Long sourceDocumentId, String sourceNumber, Long projectId, String projectCode,
                              String externalReference, Instant createdAt, String createdBy,
                              List<LineDto> lines, List<PaymentDto> payments) {
    }

    public record PayRequest(@NotNull @Positive BigDecimal amount,
                             @NotNull PaymentMethod method,
                             @Size(max = 120) String reference,
                             LocalDate paidAt,
                             @NotNull Long accountId) {
    }

    public record CancelRequest(@NotBlank @Size(max = 300) String reason) {
    }

    public record ReceiveLineRequest(@NotNull Long lineId, @NotNull @Positive BigDecimal quantity) {
    }

    public record ReceiveRequest(@NotEmpty List<@Valid ReceiveLineRequest> lines, LocalDate date) {
    }
}
