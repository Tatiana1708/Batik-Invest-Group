package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.common.PageResponse;
import cm.batikinvest.group.common.SecurityUtils;
import cm.batikinvest.group.config.AppProperties;
import cm.batikinvest.group.domain.AppUser;
import cm.batikinvest.group.domain.CustomerRequest;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.RequestAttachment;
import cm.batikinvest.group.domain.RequestNote;
import cm.batikinvest.group.domain.RequestStatusHistory;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.enums.ContactPreference;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.repository.AppUserRepository;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RequestAttachmentRepository;
import cm.batikinvest.group.repository.RequestNoteRepository;
import cm.batikinvest.group.repository.RequestStatusHistoryRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.web.dto.RequestDtos;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CustomerRequestService {

    private static final String NEXT_STEPS = "Votre demande a bien ete enregistree. Elle ne constitue ni un contrat "
            + "ni une reservation ferme : un conseiller vous contactera pour valider les details et confirmer "
            + "explicitement la suite.";

    private final CustomerRequestRepository requests;
    private final ServiceOfferRepository serviceOffers;
    private final SaleOfferRepository saleOffers;
    private final RentalOfferRepository rentalOffers;
    private final VehicleRepository vehicles;
    private final RequestNoteRepository notes;
    private final RequestStatusHistoryRepository history;
    private final RequestAttachmentRepository attachments;
    private final AppUserRepository users;
    private final ReferenceGenerator references;
    private final NotificationService notifications;
    private final AuditService audit;
    private final RateLimiter rateLimiter;
    private final AttachmentStorageService storage;
    private final AppProperties properties;

    public CustomerRequestService(CustomerRequestRepository requests, ServiceOfferRepository serviceOffers,
                                  SaleOfferRepository saleOffers, RentalOfferRepository rentalOffers,
                                  VehicleRepository vehicles, RequestNoteRepository notes,
                                  RequestStatusHistoryRepository history,
                                  RequestAttachmentRepository attachments, AppUserRepository users,
                                  ReferenceGenerator references, NotificationService notifications,
                                  AuditService audit, RateLimiter rateLimiter, AttachmentStorageService storage,
                                  AppProperties properties) {
        this.requests = requests;
        this.serviceOffers = serviceOffers;
        this.saleOffers = saleOffers;
        this.rentalOffers = rentalOffers;
        this.vehicles = vehicles;
        this.notes = notes;
        this.history = history;
        this.attachments = attachments;
        this.users = users;
        this.references = references;
        this.notifications = notifications;
        this.audit = audit;
        this.rateLimiter = rateLimiter;
        this.storage = storage;
        this.properties = properties;
    }

    @Transactional
    public RequestDtos.CreatedRequest create(RequestDtos.CreateRequest body, String clientKey) {
        if (body.website() != null && !body.website().isBlank()) {
            // Champ piege : un robot l'a rempli.
            throw ApiException.badRequest("SPAM_REJECTED", "Votre envoi n'a pas pu etre traite.");
        }
        rateLimiter.checkRequestCreation(clientKey);

        CustomerRequest request = new CustomerRequest();
        request.setReference(references.next(body.type()));
        request.setType(body.type());
        request.setChannel("SITE_WEB");
        request.setFullName(body.fullName().trim());
        request.setPhone(normalizePhone(body.phone()));
        request.setEmail(blankToNull(body.email()));
        request.setContactPreference(body.contactPreference() == null
                ? ContactPreference.TELEPHONE : body.contactPreference());
        request.setMessage(blankToNull(body.message()));
        request.setRegion(blankToNull(body.region()));
        request.setCity(blankToNull(body.city()));
        request.setDistrict(blankToNull(body.district()));
        request.setLandmark(blankToNull(body.landmark()));
        request.setDesiredStart(body.desiredStart());
        request.setDesiredEnd(body.desiredEnd());
        request.setWithDriver(body.withDriver());
        request.setBudgetAmount(body.budgetAmount());
        request.setBudgetCurrency(body.budgetAmount() == null ? null : properties.getCurrency());
        request.setSourcePage(blankToNull(body.sourcePage()));
        request.setConsentVersion(body.consentVersion().trim());
        request.setPriority(Boolean.TRUE.equals(body.urgent()) ? RequestPriority.URGENT : RequestPriority.NORMAL);
        request.setStatus(RequestStatus.NOUVELLE);

        applyTypeRules(request, body);

        Set<String> duplicates = findPossibleDuplicates(request);
        requests.save(request);

        history.save(statusEntry(request, null, RequestStatus.NOUVELLE, "CLIENT_WEB",
                "Demande enregistree depuis le site public", true));

        notifySafely(request);

        audit.record("CLIENT_WEB", "REQUEST_CREATED", "CustomerRequest", request.getId(),
                request.getType() + " / " + request.getReference() + " / " + request.getCity());

        return new RequestDtos.CreatedRequest(request.getId(), request.getReference(), request.getType(),
                request.getStatus(), request.getPriority(), request.getCreatedAt(), List.copyOf(duplicates),
                NEXT_STEPS);
    }

    private void applyTypeRules(CustomerRequest request, RequestDtos.CreateRequest body) {
        switch (body.type()) {
            case SERVICE -> {
                if (body.serviceOfferId() == null) {
                    throw ApiException.validation("Merci de choisir la prestation souhaitee.",
                            List.of("serviceOfferId : obligatoire pour une demande de service"));
                }
                ServiceOffer offer = serviceOffers.findById(body.serviceOfferId())
                        .filter(ServiceOffer::isPublished)
                        .orElseThrow(() -> ApiException.conflict("OFFER_UNAVAILABLE",
                                "Cette prestation n'est plus proposee.", List.of()));
                request.setServiceOffer(offer);
                request.setServiceCategory(offer.getCategory());
                request.setSnapshotLabel(offer.getTitle());
                request.setSnapshotConditions(offer.getConditions());
                request.setSnapshotCurrency(properties.getCurrency());
            }
            case VEHICULE_VENTE -> {
                if (body.saleOfferId() == null) {
                    throw ApiException.validation("Merci de choisir le vehicule qui vous interesse.",
                            List.of("saleOfferId : obligatoire pour une demande d'achat"));
                }
                SaleOffer offer = saleOffers.findById(body.saleOfferId())
                        .orElseThrow(() -> ApiException.notFound("Annonce introuvable."));
                if (!offer.isPublished() || !offer.getStatus().isPubliclyAvailable()
                        || !offer.getVehicle().getStatus().isPublishableForSale()) {
                    throw ApiException.conflict("OFFER_UNAVAILABLE",
                            "Ce vehicule n'est plus disponible a la vente.", List.of());
                }
                request.setSaleOffer(offer);
                request.setVehicle(offer.getVehicle());
                request.setSnapshotPriceAmount(offer.getPriceAmount());
                request.setSnapshotCurrency(offer.getCurrency());
                request.setSnapshotLabel(offer.getVehicle().label());
                request.setSnapshotConditions(offer.getConditions());
            }
            case VEHICULE_LOCATION -> {
                RentalOffer offer = resolveRentalOffer(body);
                if (!offer.isPublished()) {
                    throw ApiException.conflict("OFFER_UNAVAILABLE",
                            "Cette offre de location n'est plus disponible.", List.of());
                }
                if (!offer.getVehicle().getStatus().isRentable()) {
                    throw ApiException.conflict("VEHICLE_NOT_RENTABLE",
                            "Ce vehicule n'est pas disponible a la location.", List.of());
                }
                if (body.desiredStart() == null || body.desiredEnd() == null) {
                    throw ApiException.validation("Merci d'indiquer les dates de location souhaitees.",
                            List.of("desiredStart : obligatoire", "desiredEnd : obligatoire"));
                }
                if (!body.desiredEnd().isAfter(body.desiredStart())) {
                    throw ApiException.badRequest("INVALID_PERIOD",
                            "La date de retour doit suivre la date de depart.");
                }
                request.setRentalOffer(offer);
                request.setVehicle(offer.getVehicle());
                request.setSnapshotPriceAmount(offer.getDailyRate());
                request.setSnapshotCurrency(offer.getCurrency());
                request.setSnapshotLabel(offer.getVehicle().label() + " - location");
                request.setSnapshotConditions(offer.getConditions());
            }
            case PARTENARIAT, AUTRE -> {
                if (request.getMessage() == null) {
                    throw ApiException.validation("Merci de decrire votre demande.",
                            List.of("message : obligatoire pour ce type de demande"));
                }
            }
        }
    }

    private RentalOffer resolveRentalOffer(RequestDtos.CreateRequest body) {
        if (body.rentalOfferId() != null) {
            return rentalOffers.findById(body.rentalOfferId())
                    .orElseThrow(() -> ApiException.notFound("Offre de location introuvable."));
        }
        if (body.vehicleId() != null) {
            return rentalOffers.findByVehicleId(body.vehicleId())
                    .orElseThrow(() -> ApiException.notFound("Aucune offre de location pour ce vehicule."));
        }
        throw ApiException.validation("Merci de choisir le vehicule a louer.",
                List.of("rentalOfferId : obligatoire pour une demande de location"));
    }

    private Set<String> findPossibleDuplicates(CustomerRequest request) {
        Instant since = Instant.now().minus(Duration.ofHours(properties.getRequests().getDuplicateWindowHours()));
        Set<String> references = new LinkedHashSet<>();
        requests.findByPhoneAndCreatedAtAfter(request.getPhone(), since)
                .forEach(r -> references.add(r.getReference()));
        if (request.getEmail() != null) {
            requests.findByEmailIgnoreCaseAndCreatedAtAfter(request.getEmail(), since)
                    .forEach(r -> references.add(r.getReference()));
        }
        return references;
    }

    private void notifySafely(CustomerRequest request) {
        try {
            notifications.notifyInternal("NOUVELLE_DEMANDE", request.getReference());
        } catch (RuntimeException ignored) {
            // REC-11 : une notification en echec ne bloque jamais l'enregistrement.
        }
        try {
            notifications.notifyClient(request.getEmail(), "ACCUSE_RECEPTION", request.getReference());
        } catch (RuntimeException ignored) {
            // idem
        }
    }

    @Transactional(readOnly = true)
    public RequestDtos.Tracking track(String reference) {
        CustomerRequest request = requests.findByReference(reference.trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound(
                        "Aucune demande ne correspond a cette reference. Verifiez le numero recu."));
        List<RequestDtos.TrackingEntry> timeline = history
                .findByRequestIdAndVisibleToCustomerTrueOrderByCreatedAtDesc(request.getId()).stream()
                .map(h -> new RequestDtos.TrackingEntry(h.getToStatus(), h.getCreatedAt(), h.getNote()))
                .toList();
        return new RequestDtos.Tracking(request.getReference(), request.getType(), request.getStatus(),
                request.getPriority(), RequestMapper.subject(request), request.getDesiredStart(),
                request.getDesiredEnd(), request.getCreatedAt(), request.getUpdatedAt(), timeline);
    }

    @Transactional(readOnly = true)
    public PageResponse<RequestDtos.RequestSummary> search(RequestStatus status, RequestType type,
                                                           RequestPriority priority, Long assignedTo, String q,
                                                           Instant from, Instant to, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size <= 0 ? 20 : Math.min(size, 100));
        return PageResponse.from(
                requests.search(status, type, priority, assignedTo, blankToNull(q), from, to, pageable),
                RequestMapper::summary);
    }

    @Transactional(readOnly = true)
    public RequestDtos.RequestDetail detail(Long id) {
        CustomerRequest r = get(id);
        List<RequestDtos.NoteDto> noteDtos = notes.findByRequestIdOrderByCreatedAtDesc(id).stream()
                .map(RequestMapper::note).toList();
        List<RequestDtos.HistoryDto> historyDtos = history.findByRequestIdOrderByCreatedAtDesc(id).stream()
                .map(RequestMapper::history).toList();
        List<RequestDtos.AttachmentDto> attachmentDtos = attachments.findByRequestIdOrderByCreatedAtAsc(id).stream()
                .map(RequestMapper::attachment).toList();
        List<RequestStatus> next = new ArrayList<>(RequestWorkflow.nextStatuses(r.getStatus()));
        next.sort(Enum::compareTo);

        return new RequestDtos.RequestDetail(
                r.getId(), r.getReference(), r.getType(), r.getChannel(),
                r.getFullName(), r.getPhone(), r.getEmail(), r.getContactPreference(),
                r.getMessage(), r.getRegion(), r.getCity(), r.getDistrict(), r.getLandmark(),
                r.getServiceOffer() == null ? null : r.getServiceOffer().getId(),
                r.getServiceOffer() == null ? null : r.getServiceOffer().getTitle(),
                r.getServiceCategory(),
                r.getSaleOffer() == null ? null : r.getSaleOffer().getId(),
                r.getVehicle() == null ? null : r.getVehicle().label(),
                r.getRentalOffer() == null ? null : r.getRentalOffer().getId(),
                r.getVehicle() == null ? null : r.getVehicle().label(),
                r.getVehicle() == null ? null : r.getVehicle().getId(),
                r.getVehicle() == null ? null : r.getVehicle().label(),
                r.getDesiredStart(), r.getDesiredEnd(), r.getWithDriver(),
                r.getBudgetAmount(), r.getBudgetCurrency(), r.getPriority(), r.getStatus(),
                r.getAssignedTo() == null ? null : r.getAssignedTo().getId(),
                r.getAssignedTo() == null ? null : r.getAssignedTo().getFullName(),
                r.getSourcePage(), r.getConsentVersion(), r.getFirstResponseAt(), r.getCreatedAt(), r.getUpdatedAt(),
                r.getSnapshotPriceAmount(), r.getSnapshotCurrency(), r.getSnapshotLabel(), r.getSnapshotConditions(),
                noteDtos, historyDtos, attachmentDtos, next);
    }

    @Transactional
    public RequestDtos.RequestDetail updateStatus(Long id, RequestDtos.StatusUpdateRequest body) {
        CustomerRequest request = get(id);
        RequestStatus previous = request.getStatus();
        RequestWorkflow.assertTransition(previous, body.status());
        request.setStatus(body.status());
        if (request.getFirstResponseAt() == null) {
            request.setFirstResponseAt(Instant.now());
        }
        requests.save(request);
        history.save(statusEntry(request, previous, body.status(), SecurityUtils.actor(),
                blankToNull(body.note()), true));
        audit.record(SecurityUtils.actor(), "REQUEST_STATUS_CHANGED", "CustomerRequest", request.getId(),
                previous + " -> " + body.status() + (body.note() == null ? "" : " (" + body.note() + ")"));

        if (body.status() == RequestStatus.ACCEPTEE || body.status() == RequestStatus.REFUSEE_PERDUE
                || body.status() == RequestStatus.TERMINEE_CLOTUREE) {
            try {
                notifications.notifyClient(request.getEmail(), "STATUT_" + body.status().name(),
                        request.getReference());
            } catch (RuntimeException ignored) {
                // non bloquant
            }
        }
        return detail(id);
    }

    @Transactional
    public RequestDtos.RequestDetail assign(Long id, RequestDtos.AssignRequest body) {
        CustomerRequest request = get(id);
        if (body.userId() == null) {
            request.setAssignedTo(null);
        } else {
            AppUser user = users.findById(body.userId())
                    .filter(AppUser::isActive)
                    .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable ou inactif."));
            request.setAssignedTo(user);
        }
        requests.save(request);
        audit.record(SecurityUtils.actor(), "REQUEST_ASSIGNED", "CustomerRequest", request.getId(),
                request.getAssignedTo() == null ? "desaffectee" : "affectee a " + request.getAssignedTo().getEmail());
        return detail(id);
    }

    @Transactional
    public RequestDtos.NoteDto addNote(Long id, RequestDtos.NoteRequest body) {
        CustomerRequest request = get(id);
        RequestNote note = new RequestNote();
        note.setRequest(request);
        note.setAuthorName(SecurityUtils.actor());
        note.setBody(body.body().trim());
        note.setInternal(body.internal() == null || body.internal());
        notes.save(note);
        audit.record(SecurityUtils.actor(), "REQUEST_NOTE_ADDED", "CustomerRequest", request.getId(),
                note.isInternal() ? "note interne" : "message client");
        return RequestMapper.note(note);
    }

    @Transactional
    public RequestDtos.AttachmentDto addAttachment(String reference, MultipartFile file) {
        CustomerRequest request = requests.findByReference(reference.trim().toUpperCase())
                .orElseThrow(() -> ApiException.notFound("Demande introuvable."));
        long existing = attachments.countByRequestId(request.getId());
        if (existing >= properties.getForms().getMaxAttachments()) {
            throw ApiException.badRequest("TOO_MANY_ATTACHMENTS",
                    "Vous pouvez joindre au maximum " + properties.getForms().getMaxAttachments() + " fichiers.");
        }
        AttachmentStorageService.StoredFile stored = storage.store(file);
        RequestAttachment attachment = new RequestAttachment();
        attachment.setRequest(request);
        attachment.setFileName(stored.fileName());
        attachment.setStoredName(stored.storedName());
        attachment.setContentType(stored.contentType());
        attachment.setSizeBytes(stored.sizeBytes());
        attachments.save(attachment);
        audit.record("CLIENT_WEB", "ATTACHMENT_UPLOADED", "CustomerRequest", request.getId(),
                stored.fileName());
        return RequestMapper.attachment(attachment);
    }

    @Transactional(readOnly = true)
    public AttachmentDownload loadAttachment(Long requestId, Long attachmentId) {
        RequestAttachment attachment = attachments.findByIdAndRequestId(attachmentId, requestId)
                .orElseThrow(() -> ApiException.notFound("Piece jointe introuvable."));
        return new AttachmentDownload(attachment, storage.load(attachment.getStoredName()));
    }

    @Transactional(readOnly = true)
    public String exportCsv(RequestStatus status, RequestType type, Instant from, Instant to) {
        List<CustomerRequest> rows = requests.findForExport(status, type, from, to);
        StringBuilder csv = new StringBuilder();
        csv.append("reference;type;statut;priorite;nom;telephone;email;ville;quartier;sujet;cree_le;"
                + "premiere_reponse;source\n");
        for (CustomerRequest r : rows) {
            csv.append(cell(r.getReference())).append(';')
                    .append(cell(r.getType().name())).append(';')
                    .append(cell(r.getStatus().name())).append(';')
                    .append(cell(r.getPriority().name())).append(';')
                    .append(cell(r.getFullName())).append(';')
                    .append(cell(r.getPhone())).append(';')
                    .append(cell(r.getEmail())).append(';')
                    .append(cell(r.getCity())).append(';')
                    .append(cell(r.getDistrict())).append(';')
                    .append(cell(RequestMapper.subject(r))).append(';')
                    .append(cell(r.getCreatedAt() == null ? "" : r.getCreatedAt().toString())).append(';')
                    .append(cell(r.getFirstResponseAt() == null ? "" : r.getFirstResponseAt().toString())).append(';')
                    .append(cell(r.getSourcePage())).append('\n');
        }
        return csv.toString();
    }

    private String cell(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replace("\r", " ").replace("\n", " ").replace(";", ",");
        return "\"" + cleaned.replace("\"", "\"\"") + "\"";
    }

    private CustomerRequest get(Long id) {
        return requests.findById(id).orElseThrow(() -> ApiException.notFound("Demande introuvable."));
    }

    private RequestStatusHistory statusEntry(CustomerRequest request, RequestStatus from, RequestStatus to,
                                             String actor, String note, boolean visible) {
        RequestStatusHistory entry = new RequestStatusHistory();
        entry.setRequest(request);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setChangedBy(actor);
        entry.setNote(note);
        entry.setVisibleToCustomer(visible);
        return entry;
    }

    private String normalizePhone(String phone) {
        return phone.replaceAll("[^0-9+]", "");
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record AttachmentDownload(RequestAttachment attachment, org.springframework.core.io.Resource resource) {
    }
}
