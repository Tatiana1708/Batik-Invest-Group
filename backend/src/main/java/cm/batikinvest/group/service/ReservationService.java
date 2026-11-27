package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.common.SecurityUtils;
import cm.batikinvest.group.domain.CustomerRequest;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.RentalReservation;
import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.VehicleUnavailability;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RentalReservationRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.repository.VehicleUnavailabilityRepository;
import cm.batikinvest.group.web.dto.CatalogDtos;
import cm.batikinvest.group.web.dto.ReservationDtos;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final RentalReservationRepository reservations;
    private final VehicleUnavailabilityRepository unavailabilities;
    private final VehicleRepository vehicles;
    private final RentalOfferRepository rentalOffers;
    private final CustomerRequestRepository requests;
    private final AuditService audit;

    public ReservationService(RentalReservationRepository reservations,
                              VehicleUnavailabilityRepository unavailabilities, VehicleRepository vehicles,
                              RentalOfferRepository rentalOffers, CustomerRequestRepository requests,
                              AuditService audit) {
        this.reservations = reservations;
        this.unavailabilities = unavailabilities;
        this.vehicles = vehicles;
        this.rentalOffers = rentalOffers;
        this.requests = requests;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ReservationDtos.ReservationDto> list() {
        return reservations.findAllByOrderByStartAtDesc().stream()
                .map(r -> toDto(r, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservationDtos.VehicleCalendar calendar(Long vehicleId, LocalDateTime from, LocalDateTime to) {
        Vehicle vehicle = vehicles.findById(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicule introuvable."));
        LocalDateTime start = from == null ? LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay() : from;
        LocalDateTime end = to == null ? start.plusDays(60) : to;
        if (!end.isAfter(start)) {
            throw ApiException.badRequest("INVALID_PERIOD", "La fin de periode doit suivre le debut.");
        }
        List<ReservationDtos.ReservationDto> list = reservations
                .findBlockingOverlaps(vehicleId, start, end, null).stream()
                .map(r -> toDto(r, List.of()))
                .toList();
        List<ReservationDtos.UnavailabilityDto> blocks = unavailabilities
                .findByVehicleIdOrderByStartAtDesc(vehicleId).stream()
                .filter(u -> u.getStartAt().isBefore(end) && u.getEndAt().isAfter(start))
                .map(this::toDto)
                .toList();
        return new ReservationDtos.VehicleCalendar(vehicle.getId(), vehicle.label(), start, end, list, blocks);
    }

    @Transactional
    public ReservationDtos.ReservationDto create(ReservationDtos.CreateReservation body) {
        String actor = SecurityUtils.actor();
        Vehicle vehicle = vehicles.findById(body.vehicleId())
                .orElseThrow(() -> ApiException.notFound("Vehicule introuvable."));
        if (!vehicle.getStatus().isRentable()) {
            throw ApiException.conflict("VEHICLE_NOT_RENTABLE",
                    "Ce vehicule n'est pas disponible a la location.", List.of());
        }
        validatePeriod(body.startAt(), body.endAt());

        RentalOffer offer = null;
        if (body.rentalOfferId() != null) {
            offer = rentalOffers.findById(body.rentalOfferId())
                    .orElseThrow(() -> ApiException.notFound("Offre de location introuvable."));
        } else {
            offer = rentalOffers.findByVehicleId(vehicle.getId()).orElse(null);
        }
        CustomerRequest request = null;
        if (body.requestId() != null) {
            request = requests.findById(body.requestId())
                    .orElseThrow(() -> ApiException.notFound("Demande introuvable."));
        }

        RentalReservation reservation = new RentalReservation();
        reservation.setVehicle(vehicle);
        reservation.setRentalOffer(offer);
        reservation.setRequest(request);
        reservation.setStartAt(body.startAt());
        reservation.setEndAt(body.endAt());
        reservation.setStatus(ReservationStatus.DEMANDE_RECUE);
        reservation.setAgreedPriceAmount(body.agreedPriceAmount());
        reservation.setCurrency(body.currency() == null || body.currency().isBlank()
                ? "XAF" : body.currency().toUpperCase());
        reservation.setCreatedByName(actor);
        reservation.setNotes(body.notes());
        reservations.save(reservation);

        audit.record(actor, "RESERVATION_CREATED", "RentalReservation", reservation.getId(),
                vehicle.label() + " du " + body.startAt() + " au " + body.endAt());
        return toDto(reservation, conflictsFor(vehicle.getId(), body.startAt(), body.endAt(), null));
    }

    /**
     * La confirmation est le seul geste qui bloque le calendrier. Un chevauchement
     * est refuse sauf derogation explicite et tracee d'un administrateur.
     */
    @Transactional
    public ReservationDtos.ReservationDto updateStatus(Long id, ReservationDtos.UpdateStatus body) {
        String actor = SecurityUtils.actor();
        RentalReservation reservation = reservations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Reservation introuvable."));
        ReservationWorkflow.assertTransition(reservation.getStatus(), body.status());

        List<CatalogDtos.ConflictDto> conflicts = List.of();
        if (body.status().blocksCalendar()) {
            conflicts = conflictsFor(reservation.getVehicle().getId(), reservation.getStartAt(),
                    reservation.getEndAt(), reservation.getId());
            if (!conflicts.isEmpty()) {
                boolean override = body.overrideReason() != null && !body.overrideReason().isBlank();
                if (!override) {
                    throw ApiException.conflict("RENTAL_CONFLICT",
                            "Ce vehicule est deja engage sur cette periode. La confirmation est bloquee.",
                            conflicts.stream()
                                    .map(c -> c.kind() + " : " + c.label() + " (" + c.startAt() + " -> "
                                            + c.endAt() + ")")
                                    .toList());
                }
                if (!SecurityUtils.isAdmin()) {
                    throw ApiException.forbidden(
                            "Seul un administrateur peut deroger a un conflit de reservation.");
                }
                reservation.setOverrideReason(body.overrideReason().trim());
                audit.record(actor, "RESERVATION_OVERRIDE", "RentalReservation", reservation.getId(),
                        "Derogation tracee : " + body.overrideReason());
            }
        }

        reservation.setStatus(body.status());
        if (body.optionExpiresAt() != null) {
            reservation.setOptionExpiresAt(body.optionExpiresAt());
        } else if (body.status() == ReservationStatus.OPTION_TEMPORAIRE
                && reservation.getOptionExpiresAt() == null) {
            reservation.setOptionExpiresAt(LocalDateTime.now().plusDays(2));
        }
        reservations.save(reservation);

        audit.record(actor, "RESERVATION_STATUS_CHANGED", "RentalReservation", reservation.getId(),
                reservation.getVehicle().label() + " -> " + body.status()
                        + (body.note() == null ? "" : " (" + body.note() + ")"));
        return toDto(reservation, conflicts);
    }

    @Transactional(readOnly = true)
    public List<ReservationDtos.UnavailabilityDto> listUnavailabilities() {
        return unavailabilities.findAllByOrderByStartAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public ReservationDtos.UnavailabilityDto createUnavailability(Long vehicleId,
                                                                  ReservationDtos.CreateUnavailability body) {
        String actor = SecurityUtils.actor();
        Vehicle vehicle = vehicles.findById(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicule introuvable."));
        validatePeriod(body.startAt(), body.endAt());

        List<RentalReservation> blocking = reservations.findBlockingOverlaps(vehicleId, body.startAt(),
                body.endAt(), null);
        if (!blocking.isEmpty()) {
            boolean override = body.overrideReason() != null && !body.overrideReason().isBlank();
            if (!override) {
                throw ApiException.conflict("RESERVATION_OVERLAP",
                        "Une reservation confirmee occupe deja cette periode. Annulez-la ou motivez la derogation.",
                        blocking.stream()
                                .map(r -> "Reservation #" + r.getId() + " du " + r.getStartAt() + " au "
                                        + r.getEndAt())
                                .toList());
            }
            if (!SecurityUtils.isAdmin()) {
                throw ApiException.forbidden("Seul un administrateur peut immobiliser un vehicule deja reserve.");
            }
        }

        VehicleUnavailability block = new VehicleUnavailability();
        block.setVehicle(vehicle);
        block.setStartAt(body.startAt());
        block.setEndAt(body.endAt());
        block.setReason(body.reason().trim());
        block.setCreatedByName(actor);
        unavailabilities.save(block);

        audit.record(actor, "VEHICLE_IMMOBILIZED", "Vehicle", vehicle.getId(),
                block.getReason() + " du " + body.startAt() + " au " + body.endAt());
        return toDto(block);
    }

    /** Libere les options temporaires arrivees a echeance. */
    @Scheduled(fixedDelay = 600_000, initialDelay = 60_000)
    @Transactional
    public void expireOptions() {
        List<RentalReservation> expired = reservations.findByStatusAndOptionExpiresAtBefore(
                ReservationStatus.OPTION_TEMPORAIRE, LocalDateTime.now());
        for (RentalReservation reservation : expired) {
            reservation.setStatus(ReservationStatus.ANNULEE);
            reservations.save(reservation);
            audit.record("SYSTEME", "RESERVATION_OPTION_EXPIRED", "RentalReservation", reservation.getId(),
                    "Option expiree, vehicule libere");
            log.info("Option de reservation {} expiree", reservation.getId());
        }
    }

    private List<CatalogDtos.ConflictDto> conflictsFor(Long vehicleId, LocalDateTime start, LocalDateTime end,
                                                       Long excludeId) {
        List<CatalogDtos.ConflictDto> conflicts = new ArrayList<>();
        for (RentalReservation r : reservations.findBlockingOverlaps(vehicleId, start, end, excludeId)) {
            conflicts.add(new CatalogDtos.ConflictDto("RESERVATION", r.getId(),
                    "Reservation " + r.getStatus(), r.getStartAt(), r.getEndAt(), r.getStatus().name()));
        }
        for (VehicleUnavailability u : unavailabilities.findOverlaps(vehicleId, start, end)) {
            conflicts.add(new CatalogDtos.ConflictDto("INDISPONIBILITE", u.getId(),
                    u.getReason(), u.getStartAt(), u.getEndAt(), "MAINTENANCE"));
        }
        Vehicle vehicle = vehicles.findById(vehicleId).orElse(null);
        if (vehicle != null && vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
            conflicts.add(new CatalogDtos.ConflictDto("MAINTENANCE", vehicle.getId(),
                    "Vehicule en maintenance", start, end, "MAINTENANCE"));
        }
        return conflicts;
    }

    private void validatePeriod(LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt == null || endAt == null) {
            throw ApiException.badRequest("DATES_REQUIRED", "Les dates de depart et de retour sont obligatoires.");
        }
        if (!endAt.isAfter(startAt)) {
            throw ApiException.badRequest("INVALID_PERIOD", "La date de retour doit suivre la date de depart.");
        }
    }

    private ReservationDtos.ReservationDto toDto(RentalReservation r, List<CatalogDtos.ConflictDto> conflicts) {
        return new ReservationDtos.ReservationDto(r.getId(), r.getVehicle().getId(), r.getVehicle().label(),
                r.getRentalOffer() == null ? null : r.getRentalOffer().getId(),
                r.getRequest() == null ? null : r.getRequest().getId(),
                r.getRequest() == null ? null : r.getRequest().getReference(),
                r.getStartAt(), r.getEndAt(), r.getStatus(), r.getAgreedPriceAmount(), r.getCurrency(),
                r.getCreatedByName(), r.getNotes(), r.getOverrideReason(), r.getOptionExpiresAt(),
                r.getCreatedAt(), conflicts);
    }

    private ReservationDtos.UnavailabilityDto toDto(VehicleUnavailability u) {
        return new ReservationDtos.UnavailabilityDto(u.getId(), u.getVehicle().getId(),
                u.getVehicle().label(), u.getStartAt(), u.getEndAt(), u.getReason(),
                u.getCreatedByName(), u.getCreatedAt());
    }

    /** Total indicatif pour un nombre de jours donne (tarif journalier). */
    public BigDecimal estimate(RentalOffer offer, long days) {
        if (offer == null || offer.getDailyRate() == null) {
            return null;
        }
        return offer.getDailyRate().multiply(BigDecimal.valueOf(Math.max(days, 1)));
    }
}
