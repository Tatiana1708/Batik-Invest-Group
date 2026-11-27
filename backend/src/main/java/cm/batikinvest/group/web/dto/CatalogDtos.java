package cm.batikinvest.group.web.dto;

import cm.batikinvest.group.common.MoneyFormatter;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import cm.batikinvest.group.domain.enums.TransmissionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record ServiceDto(Long id, String slug, ServiceCategory category, String title,
                             String shortDescription, String description, List<String> benefits,
                             List<String> zones, String warranty, String conditions, String imageUrl,
                             int displayOrder, boolean published) {

        public static ServiceDto from(ServiceOffer s) {
            return new ServiceDto(s.getId(), s.getSlug(), s.getCategory(), s.getTitle(),
                    s.getShortDescription(), s.getDescription(), lines(s.getBenefits()),
                    lines(s.getInterventionZones()), s.getWarranty(), s.getConditions(), s.getImageUrl(),
                    s.getDisplayOrder(), s.isPublished());
        }
    }

    public record SaleSummary(Long id, Long vehicleId, String brand, String model, int year,
                              Integer mileageKm, FuelType fuel, TransmissionType transmission, Integer seats,
                              BigDecimal priceAmount, String currency, boolean priceOnRequest, String priceLabel,
                              String imageUrl, String location, LocalDate lastVerifiedAt) {

        public static SaleSummary from(SaleOffer offer) {
            Vehicle v = offer.getVehicle();
            return new SaleSummary(offer.getId(), v.getId(), v.getBrand(), v.getModel(), v.getYear(),
                    v.getMileageKm(), v.getFuel(), v.getTransmission(), v.getSeats(),
                    offer.getPriceAmount(), offer.getCurrency(), offer.isPriceOnRequest(),
                    CatalogDtos.priceLabel(offer), firstImage(v), v.getLocation(), v.getLastVerifiedAt());
        }
    }

    public record SaleDetail(Long id, Long vehicleId, String brand, String model, int year, Integer mileageKm,
                             FuelType fuel, TransmissionType transmission, Integer seats, String description,
                             List<String> images, BigDecimal priceAmount, String currency, boolean priceOnRequest,
                             String priceLabel, String location, LocalDate lastVerifiedAt, LocalDate validUntil,
                             String conditions) {

        public static SaleDetail from(SaleOffer offer) {
            Vehicle v = offer.getVehicle();
            return new SaleDetail(offer.getId(), v.getId(), v.getBrand(), v.getModel(), v.getYear(),
                    v.getMileageKm(), v.getFuel(), v.getTransmission(), v.getSeats(), v.getDescription(),
                    List.copyOf(v.getImageUrls()), offer.getPriceAmount(), offer.getCurrency(),
                    offer.isPriceOnRequest(), CatalogDtos.priceLabel(offer), v.getLocation(), v.getLastVerifiedAt(),
                    offer.getValidUntil(), offer.getConditions());
        }
    }

    public record RentalSummary(Long id, Long vehicleId, String brand, String model, int year, Integer seats,
                                FuelType fuel, TransmissionType transmission, BigDecimal dailyRate,
                                BigDecimal weeklyRate, BigDecimal monthlyRate, String currency,
                                boolean rateOnRequest, String dailyRateLabel, BigDecimal depositAmount,
                                int minDurationDays, Integer kmIncluded, boolean withDriverAvailable,
                                String pickupZone, String imageUrl) {

        public static RentalSummary from(RentalOffer offer) {
            Vehicle v = offer.getVehicle();
            return new RentalSummary(offer.getId(), v.getId(), v.getBrand(), v.getModel(), v.getYear(),
                    v.getSeats(), v.getFuel(), v.getTransmission(), offer.getDailyRate(),
                    offer.getWeeklyRate(), offer.getMonthlyRate(), offer.getCurrency(), offer.isRateOnRequest(),
                    rateLabel(offer), offer.getDepositAmount(), offer.getMinDurationDays(),
                    offer.getKmIncluded(), offer.isWithDriverAvailable(), offer.getPickupZone(), firstImage(v));
        }
    }

    public record RentalDetail(Long id, Long vehicleId, String brand, String model, int year, Integer seats,
                               FuelType fuel, TransmissionType transmission, String description,
                               List<String> images, BigDecimal dailyRate, BigDecimal weeklyRate,
                               BigDecimal monthlyRate, String currency, boolean rateOnRequest,
                               String dailyRateLabel, BigDecimal depositAmount, int minDurationDays,
                               Integer kmIncluded, boolean withDriverAvailable, String pickupZone,
                               String conditions, LocalDate validUntil) {

        public static RentalDetail from(RentalOffer offer) {
            Vehicle v = offer.getVehicle();
            return new RentalDetail(offer.getId(), v.getId(), v.getBrand(), v.getModel(), v.getYear(),
                    v.getSeats(), v.getFuel(), v.getTransmission(), v.getDescription(),
                    List.copyOf(v.getImageUrls()), offer.getDailyRate(), offer.getWeeklyRate(),
                    offer.getMonthlyRate(), offer.getCurrency(), offer.isRateOnRequest(), rateLabel(offer),
                    offer.getDepositAmount(), offer.getMinDurationDays(), offer.getKmIncluded(),
                    offer.isWithDriverAvailable(), offer.getPickupZone(), offer.getConditions(),
                    offer.getValidUntil());
        }
    }

    public record ConflictDto(String kind, Long id, String label, LocalDateTime startAt, LocalDateTime endAt,
                              String status) {
    }

    public record AvailabilityResponse(boolean available, String message, String priceLabel,
                                       BigDecimal estimatedTotal, String currency,
                                       List<ConflictDto> conflicts) {
    }

    public static String priceLabel(SaleOffer offer) {
        if (offer.isPriceOnRequest() || offer.getPriceAmount() == null) {
            return "Prix sur demande";
        }
        return MoneyFormatter.label(offer.getPriceAmount(), offer.getCurrency());
    }

    public static String rateLabel(RentalOffer offer) {
        if (offer.isRateOnRequest() || offer.getDailyRate() == null) {
            return "Tarif sur demande";
        }
        return MoneyFormatter.label(offer.getDailyRate(), offer.getCurrency()) + " / jour";
    }

    private static String firstImage(Vehicle vehicle) {
        return vehicle.getImageUrls().isEmpty() ? null : vehicle.getImageUrls().get(0);
    }

    private static List<String> lines(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("\\r?\\n"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
