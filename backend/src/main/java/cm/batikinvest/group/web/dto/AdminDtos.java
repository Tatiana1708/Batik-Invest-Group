package cm.batikinvest.group.web.dto;

import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.OwnerType;
import cm.batikinvest.group.domain.enums.SaleOfferStatus;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import cm.batikinvest.group.domain.enums.TransmissionType;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record VehicleRequest(
            @Size(max = 40) String internalReference,
            @NotBlank @Size(max = 60) String brand,
            @NotBlank @Size(max = 80) String model,
            @Min(1950) @Max(2100) int year,
            Integer mileageKm,
            FuelType fuel,
            TransmissionType transmission,
            Integer seats,
            @Size(max = 4000) String description,
            OwnerType ownerType,
            VehicleStatus status,
            LocalDate lastVerifiedAt,
            @Size(max = 120) String location,
            List<String> imageUrls) {
    }

    public record SaleOfferRequest(
            @DecimalMin("0") BigDecimal priceAmount,
            @Size(min = 3, max = 3) String currency,
            Boolean priceOnRequest,
            SaleOfferStatus status,
            LocalDate validUntil,
            @Size(max = 4000) String conditions) {
    }

    public record RentalOfferRequest(
            @DecimalMin("0") BigDecimal dailyRate,
            @DecimalMin("0") BigDecimal weeklyRate,
            @DecimalMin("0") BigDecimal monthlyRate,
            @Size(min = 3, max = 3) String currency,
            Boolean rateOnRequest,
            @DecimalMin("0") BigDecimal depositAmount,
            @Min(1) Integer minDurationDays,
            Integer kmIncluded,
            Boolean withDriverAvailable,
            @Size(max = 160) String pickupZone,
            @Size(max = 4000) String conditions,
            LocalDate validUntil) {
    }

    public record ServiceRequest(
            @Pattern(regexp = "^[a-z0-9-]{3,80}$", message = "Slug en minuscules, chiffres et tirets")
            String slug,
            @NotNull ServiceCategory category,
            @NotBlank @Size(max = 140) String title,
            @NotBlank @Size(max = 300) String shortDescription,
            @NotBlank String description,
            List<String> benefits,
            List<String> zones,
            @Size(max = 2000) String warranty,
            @Size(max = 4000) String conditions,
            @Size(max = 500) String imageUrl,
            Integer displayOrder,
            Boolean published) {
    }

    public record PublicationRequest(boolean published) {
    }

    public record VehicleStatusRequest(@NotNull VehicleStatus status) {
    }

    public record SaleOfferAdmin(Long id, BigDecimal priceAmount, String currency, boolean priceOnRequest,
                                 SaleOfferStatus status, boolean published, Instant publishedAt,
                                 LocalDate validUntil, String conditions) {
    }

    public record RentalOfferAdmin(Long id, BigDecimal dailyRate, BigDecimal weeklyRate, BigDecimal monthlyRate,
                                   String currency, boolean rateOnRequest, BigDecimal depositAmount,
                                   int minDurationDays, Integer kmIncluded, boolean withDriverAvailable,
                                   String pickupZone, String conditions, LocalDate validUntil, boolean published) {
    }

    public record AdminVehicle(Long id, String internalReference, String brand, String model, int year,
                               Integer mileageKm, FuelType fuel, TransmissionType transmission, Integer seats,
                               String description, OwnerType ownerType, VehicleStatus status,
                               LocalDate lastVerifiedAt, String location, List<String> imageUrls,
                               SaleOfferAdmin saleOffer, RentalOfferAdmin rentalOffer, Instant createdAt) {
    }

    public record CountByLabel(String key, String label, long count) {
    }

    public record UpcomingRental(Long id, String vehicleLabel, LocalDateTime startAt, LocalDateTime endAt,
                                 String status, String requestReference) {
    }

    public record Dashboard(long totalRequests, long newRequests, long unassignedRequests, long overdueRequests,
                            long requestsLast7Days, long publishedSaleOffers, long publishedRentalOffers,
                            long publishedServices, long upcomingConfirmedRentals, long unverifiedListings,
                            long immobilizedVehicles, long failedNotifications,
                            List<CountByLabel> byStatus, List<CountByLabel> byType,
                            List<CountByLabel> byService, List<UpcomingRental> upcomingRentals,
                            List<RequestDtos.RequestSummary> recentRequests) {
    }

    public record AuditEntry(Long id, String actor, String action, String entityType, String entityId,
                             String details, String result, Instant createdAt) {
    }

    public record NotificationEntry(Long id, String channel, String recipient, String template,
                                    String requestReference, String status, String errorMessage,
                                    Instant createdAt) {
    }
}
