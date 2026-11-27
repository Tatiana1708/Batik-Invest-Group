package cm.renova.gestion.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record SettingsDto(Long id, String companyName, String address, String phone, String email,
                              String taxId, String currency, BigDecimal defaultVatRate, boolean vatEnabled,
                              String invoiceFooter, String bankDetails) {
    }

    public record UpdateSettingsRequest(@NotBlank @Size(max = 160) String companyName,
                                        @Size(max = 240) String address,
                                        @Size(max = 40) String phone,
                                        @Email @Size(max = 140) String email,
                                        @Size(max = 60) String taxId,
                                        @Size(max = 8) String currency,
                                        @PositiveOrZero BigDecimal defaultVatRate,
                                        boolean vatEnabled,
                                        @Size(max = 600) String invoiceFooter,
                                        @Size(max = 200) String bankDetails) {
    }

    public record AuditLogDto(Long id, String actor, String action, String entityType, Long entityId,
                              String details, Instant occurredAt) {
    }
}
