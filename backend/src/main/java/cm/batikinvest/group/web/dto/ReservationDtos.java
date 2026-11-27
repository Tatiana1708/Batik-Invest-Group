package cm.batikinvest.group.web.dto;

import cm.batikinvest.group.domain.enums.ReservationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record CreateReservation(
            @NotNull Long vehicleId,
            Long rentalOfferId,
            Long requestId,
            @NotNull(message = "La date de depart est obligatoire") LocalDateTime startAt,
            @NotNull(message = "La date de retour est obligatoire") LocalDateTime endAt,
            BigDecimal agreedPriceAmount,
            String currency,
            @Size(max = 2000) String notes) {
    }

    public record UpdateStatus(
            @NotNull ReservationStatus status,
            @Size(max = 500) String note,
            @Size(max = 500) String overrideReason,
            LocalDateTime optionExpiresAt) {
    }

    public record ReservationDto(Long id, Long vehicleId, String vehicleLabel, Long rentalOfferId,
                                 Long requestId, String requestReference, LocalDateTime startAt,
                                 LocalDateTime endAt, ReservationStatus status, BigDecimal agreedPriceAmount,
                                 String currency, String createdByName, String notes, String overrideReason,
                                 LocalDateTime optionExpiresAt, Instant createdAt,
                                 List<CatalogDtos.ConflictDto> conflicts) {
    }

    public record VehicleCalendar(Long vehicleId, String vehicleLabel, LocalDateTime from, LocalDateTime to,
                                  List<ReservationDto> reservations,
                                  List<UnavailabilityDto> unavailabilities) {
    }

    public record UnavailabilityDto(Long id, Long vehicleId, String vehicleLabel, LocalDateTime startAt,
                                    LocalDateTime endAt, String reason, String createdByName, Instant createdAt) {
    }

    public record CreateUnavailability(@NotNull LocalDateTime startAt, @NotNull LocalDateTime endAt,
                                       @NotNull @Size(max = 300) String reason,
                                       @Size(max = 500) String overrideReason) {
    }
}
