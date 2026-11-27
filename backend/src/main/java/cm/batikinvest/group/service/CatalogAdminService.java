package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.common.SecurityUtils;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.enums.SaleOfferStatus;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.web.dto.AdminDtos;
import cm.batikinvest.group.web.dto.CatalogDtos;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogAdminService {

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private final VehicleRepository vehicles;
    private final SaleOfferRepository saleOffers;
    private final RentalOfferRepository rentalOffers;
    private final ServiceOfferRepository serviceOffers;
    private final AuditService audit;
    private final SecureRandom random = new SecureRandom();

    public CatalogAdminService(VehicleRepository vehicles, SaleOfferRepository saleOffers,
                               RentalOfferRepository rentalOffers, ServiceOfferRepository serviceOffers,
                               AuditService audit) {
        this.vehicles = vehicles;
        this.saleOffers = saleOffers;
        this.rentalOffers = rentalOffers;
        this.serviceOffers = serviceOffers;
        this.audit = audit;
    }

    /* ----------------------------- Vehicules ----------------------------- */

    @Transactional(readOnly = true)
    public List<AdminDtos.AdminVehicle> listVehicles() {
        return vehicles.findAllByOrderByCreatedAtDesc().stream().map(this::toAdminVehicle).toList();
    }

    @Transactional
    public AdminDtos.AdminVehicle createVehicle(AdminDtos.VehicleRequest body) {
        Vehicle vehicle = new Vehicle();
        applyVehicle(vehicle, body);
        if (vehicle.getInternalReference() == null) {
            vehicle.setInternalReference(nextReference());
        }
        vehicles.save(vehicle);
        audit.record(SecurityUtils.actor(), "VEHICLE_CREATED", "Vehicle", vehicle.getId(), vehicle.label());
        return toAdminVehicle(vehicle);
    }

    @Transactional
    public AdminDtos.AdminVehicle updateVehicle(Long id, AdminDtos.VehicleRequest body) {
        Vehicle vehicle = getVehicle(id);
        applyVehicle(vehicle, body);
        if (vehicle.getInternalReference() == null) {
            vehicle.setInternalReference(nextReference());
        }
        vehicles.save(vehicle);
        audit.record(SecurityUtils.actor(), "VEHICLE_UPDATED", "Vehicle", vehicle.getId(), vehicle.label());
        return toAdminVehicle(vehicle);
    }

    /** Un vehicule vendu, retire ou en maintenance est automatiquement depublie. */
    @Transactional
    public AdminDtos.AdminVehicle updateVehicleStatus(Long id, VehicleStatus status) {
        Vehicle vehicle = getVehicle(id);
        vehicle.setStatus(status);
        vehicles.save(vehicle);
        saleOffers.findByVehicleId(id).ifPresent(offer -> {
            if (!status.isPublishableForSale() && offer.isPublished()) {
                offer.setPublished(false);
                saleOffers.save(offer);
            }
        });
        rentalOffers.findByVehicleId(id).ifPresent(offer -> {
            if (!status.isRentable() && offer.isPublished()) {
                offer.setPublished(false);
                rentalOffers.save(offer);
            }
        });
        audit.record(SecurityUtils.actor(), "VEHICLE_STATUS_CHANGED", "Vehicle", id, "-> " + status);
        return toAdminVehicle(vehicle);
    }

    private void applyVehicle(Vehicle vehicle, AdminDtos.VehicleRequest body) {
        String reference = body.internalReference() == null || body.internalReference().isBlank()
                ? null : body.internalReference().trim().toUpperCase();
        if (reference != null && !reference.equals(vehicle.getInternalReference())
                && vehicles.existsByInternalReference(reference)) {
            throw ApiException.conflict("REFERENCE_EXISTS", "Cette reference interne existe deja.", List.of());
        }
        vehicle.setInternalReference(reference);
        vehicle.setBrand(body.brand().trim());
        vehicle.setModel(body.model().trim());
        vehicle.setYear(body.year());
        vehicle.setMileageKm(body.mileageKm());
        if (body.fuel() != null) {
            vehicle.setFuel(body.fuel());
        }
        if (body.transmission() != null) {
            vehicle.setTransmission(body.transmission());
        }
        vehicle.setSeats(body.seats());
        vehicle.setDescription(body.description());
        if (body.ownerType() != null) {
            vehicle.setOwnerType(body.ownerType());
        }
        if (body.status() != null) {
            vehicle.setStatus(body.status());
        }
        vehicle.setLastVerifiedAt(body.lastVerifiedAt());
        vehicle.setLocation(body.location());
        if (body.imageUrls() != null) {
            vehicle.setImageUrls(body.imageUrls().stream().filter(u -> u != null && !u.isBlank()).toList());
        }
    }

    /* ----------------------------- Vente ----------------------------- */

    @Transactional
    public AdminDtos.SaleOfferAdmin upsertSaleOffer(Long vehicleId, AdminDtos.SaleOfferRequest body) {
        Vehicle vehicle = getVehicle(vehicleId);
        SaleOffer offer = saleOffers.findByVehicleId(vehicleId).orElseGet(() -> {
            SaleOffer created = new SaleOffer();
            created.setVehicle(vehicle);
            return created;
        });
        if (body.priceAmount() != null) {
            offer.setPriceAmount(body.priceAmount());
        }
        if (body.currency() != null) {
            offer.setCurrency(body.currency().toUpperCase());
        }
        if (body.priceOnRequest() != null) {
            offer.setPriceOnRequest(body.priceOnRequest());
        }
        if (body.status() != null) {
            offer.setStatus(body.status());
            if (!body.status().isPubliclyAvailable()) {
                offer.setPublished(false);
            }
        }
        offer.setValidUntil(body.validUntil());
        offer.setConditions(body.conditions());
        saleOffers.save(offer);
        audit.record(SecurityUtils.actor(), "SALE_OFFER_SAVED", "SaleOffer", offer.getId(), vehicle.label());
        return toAdminSale(offer);
    }

    /**
     * Une annonce vendue, en brouillon ou sur un vehicule indisponible ne peut
     * jamais etre publiee (REC-13).
     */
    @Transactional
    public AdminDtos.SaleOfferAdmin publishSaleOffer(Long vehicleId, boolean published) {
        Vehicle vehicle = getVehicle(vehicleId);
        SaleOffer offer = saleOffers.findByVehicleId(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Aucune annonce de vente pour ce vehicule."));
        if (published) {
            if (!offer.getStatus().isPubliclyAvailable()) {
                throw ApiException.conflict("SALE_OFFER_NOT_AVAILABLE",
                        "Seule une annonce disponible peut etre publiee (statut actuel : " + offer.getStatus() + ").",
                        List.of());
            }
            if (!vehicle.getStatus().isPublishableForSale()) {
                throw ApiException.conflict("VEHICLE_NOT_AVAILABLE",
                        "Le vehicule n'est pas disponible a la vente (statut : " + vehicle.getStatus() + ").",
                        List.of());
            }
            if (!offer.isPriceOnRequest() && (offer.getPriceAmount() == null
                    || offer.getPriceAmount().signum() <= 0)) {
                throw ApiException.conflict("PRICE_REQUIRED",
                        "Renseignez un prix ou activez le prix sur demande avant publication.", List.of());
            }
            offer.setPublished(true);
            offer.setPublishedAt(Instant.now());
        } else {
            offer.setPublished(false);
        }
        saleOffers.save(offer);
        audit.record(SecurityUtils.actor(), published ? "SALE_OFFER_PUBLISHED" : "SALE_OFFER_UNPUBLISHED",
                "SaleOffer", offer.getId(), vehicle.label());
        return toAdminSale(offer);
    }

    /* ----------------------------- Location ----------------------------- */

    @Transactional
    public AdminDtos.RentalOfferAdmin upsertRentalOffer(Long vehicleId, AdminDtos.RentalOfferRequest body) {
        Vehicle vehicle = getVehicle(vehicleId);
        RentalOffer offer = rentalOffers.findByVehicleId(vehicleId).orElseGet(() -> {
            RentalOffer created = new RentalOffer();
            created.setVehicle(vehicle);
            return created;
        });
        if (body.dailyRate() != null) {
            offer.setDailyRate(body.dailyRate());
        }
        if (body.weeklyRate() != null) {
            offer.setWeeklyRate(body.weeklyRate());
        }
        if (body.monthlyRate() != null) {
            offer.setMonthlyRate(body.monthlyRate());
        }
        if (body.currency() != null) {
            offer.setCurrency(body.currency().toUpperCase());
        }
        if (body.rateOnRequest() != null) {
            offer.setRateOnRequest(body.rateOnRequest());
        }
        if (body.depositAmount() != null) {
            offer.setDepositAmount(body.depositAmount());
        }
        if (body.minDurationDays() != null) {
            offer.setMinDurationDays(body.minDurationDays());
        }
        offer.setKmIncluded(body.kmIncluded());
        if (body.withDriverAvailable() != null) {
            offer.setWithDriverAvailable(body.withDriverAvailable());
        }
        offer.setPickupZone(body.pickupZone());
        offer.setConditions(body.conditions());
        offer.setValidUntil(body.validUntil());
        rentalOffers.save(offer);
        audit.record(SecurityUtils.actor(), "RENTAL_OFFER_SAVED", "RentalOffer", offer.getId(), vehicle.label());
        return toAdminRental(offer);
    }

    @Transactional
    public AdminDtos.RentalOfferAdmin publishRentalOffer(Long vehicleId, boolean published) {
        Vehicle vehicle = getVehicle(vehicleId);
        RentalOffer offer = rentalOffers.findByVehicleId(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Aucune offre de location pour ce vehicule."));
        if (published) {
            if (!vehicle.getStatus().isRentable()) {
                throw ApiException.conflict("VEHICLE_NOT_RENTABLE",
                        "Le vehicule n'est pas disponible a la location (statut : " + vehicle.getStatus() + ").",
                        List.of());
            }
            if (!offer.isRateOnRequest() && !offer.hasCompleteRate()) {
                throw ApiException.conflict("RATE_REQUIRED",
                        "Renseignez un tarif journalier ou activez le tarif sur demande.", List.of());
            }
            offer.setPublished(true);
        } else {
            offer.setPublished(false);
        }
        rentalOffers.save(offer);
        audit.record(SecurityUtils.actor(), published ? "RENTAL_OFFER_PUBLISHED" : "RENTAL_OFFER_UNPUBLISHED",
                "RentalOffer", offer.getId(), vehicle.label());
        return toAdminRental(offer);
    }

    /* ----------------------------- Prestations ----------------------------- */

    @Transactional(readOnly = true)
    public List<CatalogDtos.ServiceDto> listServices() {
        return serviceOffers.findAllByOrderByDisplayOrderAscTitleAsc().stream()
                .map(CatalogDtos.ServiceDto::from)
                .toList();
    }

    @Transactional
    public CatalogDtos.ServiceDto createService(AdminDtos.ServiceRequest body) {
        if (serviceOffers.findBySlug(body.slug()).isPresent()) {
            throw ApiException.conflict("SLUG_EXISTS", "Ce slug est deja utilise.", List.of());
        }
        ServiceOffer offer = new ServiceOffer();
        applyService(offer, body);
        serviceOffers.save(offer);
        audit.record(SecurityUtils.actor(), "SERVICE_CREATED", "ServiceOffer", offer.getId(), offer.getTitle());
        return CatalogDtos.ServiceDto.from(offer);
    }

    @Transactional
    public CatalogDtos.ServiceDto updateService(Long id, AdminDtos.ServiceRequest body) {
        ServiceOffer offer = serviceOffers.findById(id)
                .orElseThrow(() -> ApiException.notFound("Prestation introuvable."));
        if (!offer.getSlug().equals(body.slug()) && serviceOffers.findBySlug(body.slug()).isPresent()) {
            throw ApiException.conflict("SLUG_EXISTS", "Ce slug est deja utilise.", List.of());
        }
        applyService(offer, body);
        serviceOffers.save(offer);
        audit.record(SecurityUtils.actor(), "SERVICE_UPDATED", "ServiceOffer", offer.getId(), offer.getTitle());
        return CatalogDtos.ServiceDto.from(offer);
    }

    @Transactional
    public CatalogDtos.ServiceDto publishService(Long id, boolean published) {
        ServiceOffer offer = serviceOffers.findById(id)
                .orElseThrow(() -> ApiException.notFound("Prestation introuvable."));
        offer.setPublished(published);
        serviceOffers.save(offer);
        audit.record(SecurityUtils.actor(), published ? "SERVICE_PUBLISHED" : "SERVICE_UNPUBLISHED",
                "ServiceOffer", offer.getId(), offer.getTitle());
        return CatalogDtos.ServiceDto.from(offer);
    }

    private void applyService(ServiceOffer offer, AdminDtos.ServiceRequest body) {
        offer.setSlug(body.slug());
        offer.setCategory(body.category());
        offer.setTitle(body.title().trim());
        offer.setShortDescription(body.shortDescription().trim());
        offer.setDescription(body.description().trim());
        offer.setBenefits(join(body.benefits()));
        offer.setInterventionZones(join(body.zones()));
        offer.setWarranty(body.warranty());
        offer.setConditions(body.conditions());
        offer.setImageUrl(body.imageUrl());
        if (body.displayOrder() != null) {
            offer.setDisplayOrder(body.displayOrder());
        }
        if (body.published() != null) {
            offer.setPublished(body.published());
        }
    }

    private String join(List<String> lines) {
        return lines == null ? null : lines.stream()
                .filter(l -> l != null && !l.isBlank())
                .map(String::trim)
                .reduce((a, b) -> a + "\n" + b)
                .orElse(null);
    }

    /* ----------------------------- Mapping ----------------------------- */

    private Vehicle getVehicle(Long id) {
        return vehicles.findById(id).orElseThrow(() -> ApiException.notFound("Vehicule introuvable."));
    }

    private String nextReference() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder builder = new StringBuilder("VH-").append(LocalDate.now().getYear()).append('-');
            for (int i = 0; i < 4; i++) {
                builder.append(ALPHABET[random.nextInt(ALPHABET.length)]);
            }
            String reference = builder.toString();
            if (!vehicles.existsByInternalReference(reference)) {
                return reference;
            }
        }
        throw new IllegalStateException("Impossible de generer une reference vehicule");
    }

    private AdminDtos.AdminVehicle toAdminVehicle(Vehicle v) {
        SaleOffer sale = saleOffers.findByVehicleId(v.getId()).orElse(null);
        RentalOffer rental = rentalOffers.findByVehicleId(v.getId()).orElse(null);
        return new AdminDtos.AdminVehicle(v.getId(), v.getInternalReference(), v.getBrand(), v.getModel(),
                v.getYear(), v.getMileageKm(), v.getFuel(), v.getTransmission(), v.getSeats(), v.getDescription(),
                v.getOwnerType(), v.getStatus(), v.getLastVerifiedAt(), v.getLocation(),
                List.copyOf(v.getImageUrls()),
                sale == null ? null : toAdminSale(sale),
                rental == null ? null : toAdminRental(rental),
                v.getCreatedAt());
    }

    private AdminDtos.SaleOfferAdmin toAdminSale(SaleOffer o) {
        return new AdminDtos.SaleOfferAdmin(o.getId(), o.getPriceAmount(), o.getCurrency(), o.isPriceOnRequest(),
                o.getStatus(), o.isPublished(), o.getPublishedAt(), o.getValidUntil(), o.getConditions());
    }

    private AdminDtos.RentalOfferAdmin toAdminRental(RentalOffer o) {
        return new AdminDtos.RentalOfferAdmin(o.getId(), o.getDailyRate(), o.getWeeklyRate(),
                o.getMonthlyRate(), o.getCurrency(), o.isRateOnRequest(), o.getDepositAmount(),
                o.getMinDurationDays(), o.getKmIncluded(), o.isWithDriverAvailable(), o.getPickupZone(),
                o.getConditions(), o.getValidUntil(), o.isPublished());
    }
}
