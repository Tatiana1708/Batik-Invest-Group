package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.TreasuryAccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class TreasuryDtos {

    private TreasuryDtos() {
    }

    public record AccountDto(Long id, String name, String type, String currency,
                             BigDecimal openingBalance, BigDecimal balance, String bankReference,
                             boolean active) {
    }

    public record CreateAccountRequest(@NotBlank @Size(max = 80) String name,
                                       @NotNull TreasuryAccountType type,
                                       @Size(max = 8) String currency,
                                       @PositiveOrZero BigDecimal openingBalance,
                                       @Size(max = 120) String bankReference) {
    }

    public record EntryDto(Long id, Long accountId, String accountName, String direction,
                           BigDecimal amount, String category, String label, LocalDate entryDate,
                           String reference, boolean reconciled, String transferGroup,
                           String sourceType, Long sourceId, String createdBy, Instant createdAt) {
    }

    public record EntryRequest(@NotNull Long accountId,
                               @NotBlank String direction,
                               @NotNull @Positive BigDecimal amount,
                               @Size(max = 80) String category,
                               @NotBlank @Size(max = 240) String label,
                               LocalDate entryDate,
                               @Size(max = 120) String reference) {
    }

    public record TransferRequest(@NotNull Long fromAccountId,
                                  @NotNull Long toAccountId,
                                  @NotNull @Positive BigDecimal amount,
                                  @NotBlank @Size(max = 240) String label,
                                  LocalDate entryDate) {
    }

    public record StatementDto(Long accountId, String accountName, LocalDate from, LocalDate to,
                               BigDecimal openingBalance, BigDecimal receipts, BigDecimal expenses,
                               BigDecimal transfersIn, BigDecimal transfersOut, BigDecimal closingBalance,
                               List<EntryDto> entries) {
    }
}
