package cm.batikinvest.group.web.dto;

import cm.batikinvest.group.domain.enums.ContactPreference;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class RequestDtos {

    private RequestDtos() {
    }

    /** Corps unique pour les quatre parcours publics (service, vente, location, autre). */
    public record CreateRequest(
            @NotNull(message = "Le type de demande est obligatoire") RequestType type,
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 160) String fullName,
            @NotBlank(message = "Le telephone est obligatoire")
            @Pattern(regexp = "^[+0-9][0-9 .()\\-]{5,24}$",
                    message = "Numero invalide : formats locaux et internationaux acceptes")
            String phone,
            @Email(message = "Format d'email invalide") @Size(max = 160) String email,
            ContactPreference contactPreference,
            @Size(max = 4000, message = "4000 caracteres maximum") String message,
            Long serviceOfferId,
            Long saleOfferId,
            Long rentalOfferId,
            Long vehicleId,
            @Size(max = 80) String region,
            @Size(max = 80) String city,
            @Size(max = 120) String district,
            @Size(max = 200) String landmark,
            LocalDateTime desiredStart,
            LocalDateTime desiredEnd,
            Boolean withDriver,
            @DecimalMin(value = "0", message = "Le budget ne peut pas etre negatif") BigDecimal budgetAmount,
            Boolean urgent,
            @Size(max = 300) String sourcePage,
            @NotBlank(message = "Le consentement est obligatoire") @Size(max = 40) String consentVersion,
            String website) {
    }

    public record CreatedRequest(Long id, String reference, RequestType type, RequestStatus status,
                                 RequestPriority priority, Instant createdAt, List<String> possibleDuplicates,
                                 String nextSteps) {
    }

    public record TrackingEntry(RequestStatus status, Instant at, String note) {
    }

    public record Tracking(String reference, RequestType type, RequestStatus status, RequestPriority priority,
                           String subject, LocalDateTime desiredStart, LocalDateTime desiredEnd,
                           Instant createdAt, Instant updatedAt, List<TrackingEntry> timeline) {
    }

    public record RequestSummary(Long id, String reference, RequestType type, RequestStatus status,
                                 RequestPriority priority, String fullName, String phone, String email,
                                 String subject, String city, String district, Instant createdAt,
                                 Instant firstResponseAt, Long assignedToId, String assignedToName) {
    }

    public record NoteDto(Long id, String authorName, String body, boolean internal, Instant createdAt) {
    }

    public record HistoryDto(RequestStatus fromStatus, RequestStatus toStatus, String changedBy, String note,
                             Instant createdAt) {
    }

    public record AttachmentDto(Long id, String fileName, String contentType, long sizeBytes, Instant createdAt) {
    }

    public record RequestDetail(
            Long id, String reference, RequestType type, String channel,
            String fullName, String phone, String email, ContactPreference contactPreference,
            String message, String region, String city, String district, String landmark,
            Long serviceOfferId, String serviceTitle, ServiceCategory serviceCategory,
            Long saleOfferId, String saleOfferLabel, Long rentalOfferId, String rentalOfferLabel,
            Long vehicleId, String vehicleLabel,
            LocalDateTime desiredStart, LocalDateTime desiredEnd, Boolean withDriver,
            BigDecimal budgetAmount, String budgetCurrency, RequestPriority priority, RequestStatus status,
            Long assignedToId, String assignedToName, String sourcePage, String consentVersion,
            Instant firstResponseAt, Instant createdAt, Instant updatedAt,
            BigDecimal snapshotPriceAmount, String snapshotCurrency, String snapshotLabel,
            String snapshotConditions, List<NoteDto> notes, List<HistoryDto> history,
            List<AttachmentDto> attachments, List<RequestStatus> allowedNextStatuses) {
    }

    public record StatusUpdateRequest(@NotNull RequestStatus status, @Size(max = 500) String note) {
    }

    public record AssignRequest(Long userId) {
    }

    public record NoteRequest(@NotBlank @Size(max = 4000) String body, Boolean internal) {
    }
}
