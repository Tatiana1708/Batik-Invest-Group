package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.common.PageResponse;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.RentalReservation;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.VehicleUnavailability;
import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.TransmissionType;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RentalReservationRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleUnavailabilityRepository;
import cm.batikinvest.group.web.dto.CatalogDtos;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    private final ServiceOfferRepository services;
    private final SaleOfferRepository saleOffers;
    private final RentalOfferRepository rentalOffers;
    private final RentalReservationRepository reservations;
    private final VehicleUnavailabilityRepository unavailabilities;

    public CatalogService(ServiceOfferRepository services, SaleOfferRepository saleOffers,
                          RentalOfferRepository rentalOffers, RentalReservationRepository reservations,
                          VehicleUnavailabilityRepository unavailabilities) {
        this.services = services;
        this.saleOffers = saleOffers;
        this.rentalOffers = rentalOffers;
        this.reservations = reservations;
        this.unavailabilities = unavailabilities;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ServiceDto> listServices() {
        return services.findByPublishedTrueOrderByDisplayOrderAscTitleAsc().stream()
                .map(CatalogDtos.ServiceDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.ServiceDto service(String slug) {
        return services.findBySlugAndPublishedTrue(slug)
                .map(CatalogDtos.ServiceDto::from)
                .orElseThrow(() -> ApiException.notFound("Prestation introuvable."));
    }

    @Transactional(readOnly = true)
    public PageResponse<CatalogDtos.SaleSummary> searchSaleOffers(String q, String brand, FuelType fuel,
                                                                  TransmissionType transmission, Integer yearMin,
                                                                  Integer yearMax, BigDecimal priceMin,
                                                                  BigDecimal priceMax, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), clamp(size),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(
                saleOffers.searchPublic(blankToNull(q), blankToNull(brand), fuel, transmission, yearMin, yearMax,
                        priceMin, priceMax, pageable),
                CatalogDtos.SaleSummary::from);
    }

    @Transactional(readOnly = true)
    public CatalogDtos.SaleDetail saleDetail(Long id) {
        SaleOffer offer = saleOffers.findById(id)
                .filter(SaleOffer::isPublished)
                .orElseThrow(() -> ApiException.notFound("Annonce introuvable."));
        return CatalogDtos.SaleDetail.from(offer);
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.RentalSummary> listRentalOffers() {
        return rentalOffers.findByPublishedTrueOrderByCreatedAtDesc().stream()
                .map(CatalogDtos.RentalSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.RentalDetail rentalDetail(Long id) {
        RentalOffer offer = rentalOffers.findById(id)
                .filter(RentalOffer::isPublished)
                .orElseThrow(() -> ApiException.notFound("Offre de location introuvable."));
        return CatalogDtos.RentalDetail.from(offer);
    }

    /**
     * Disponibilite indicative : ne vaut pas reservation. Seule une confirmation
     * explicite de l'equipe bloque le calendrier.
     */
    @Transactional(readOnly = true)
    public CatalogDtos.AvailabilityResponse checkAvailability(Long rentalOfferId, LocalDateTime startAt,
                                                              LocalDateTime endAt) {
        RentalOffer offer = rentalOffers.findById(rentalOfferId)
                .filter(RentalOffer::isPublished)
                .orElseThrow(() -> ApiException.notFound("Offre de location introuvable."));
        validatePeriod(startAt, endAt);

        List<CatalogDtos.ConflictDto> conflicts = new ArrayList<>();
        for (VehicleUnavailability u : unavailabilities.findOverlaps(offer.getVehicle().getId(), startAt, endAt)) {
            conflicts.add(new CatalogDtos.ConflictDto("INDISPONIBILITE", u.getId(),
                    "Vehicule immobilise : " + u.getReason(), u.getStartAt(), u.getEndAt(), "MAINTENANCE"));
        }
        for (RentalReservation r : reservations.findBlockingOverlaps(offer.getVehicle().getId(), startAt, endAt, null)) {
            conflicts.add(new CatalogDtos.ConflictDto("RESERVATION", r.getId(),
                    "Periode deja reservee", r.getStartAt(), r.getEndAt(), r.getStatus().name()));
        }

        long days = Math.max(1, ChronoUnit.DAYS.between(startAt.toLocalDate(), endAt.toLocalDate()));
        BigDecimal estimatedTotal = offer.getDailyRate() == null ? null
                : offer.getDailyRate().multiply(BigDecimal.valueOf(days));

        String message = conflicts.isEmpty()
                ? "Le vehicule semble disponible sur cette periode. La reservation doit etre confirmee par notre equipe."
                : "Le vehicule n'est pas disponible sur toute la periode demandee.";
        return new CatalogDtos.AvailabilityResponse(conflicts.isEmpty(), message, CatalogDtos.rateLabel(offer),
                estimatedTotal, offer.getCurrency(), conflicts);
    }

    private void validatePeriod(LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt == null || endAt == null) {
            throw ApiException.badRequest("DATES_REQUIRED", "Les dates de depart et de retour sont obligatoires.");
        }
        if (!endAt.isAfter(startAt)) {
            throw ApiException.badRequest("INVALID_PERIOD", "La date de retour doit suivre la date de depart.");
        }
        if (startAt.isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw ApiException.badRequest("PAST_DATE", "La date de depart ne peut pas etre dans le passe.");
        }
    }

    private int clamp(int size) {
        if (size <= 0) {
            return 12;
        }
        return Math.min(size, 48);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
