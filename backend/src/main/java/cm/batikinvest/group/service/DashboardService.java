package cm.batikinvest.group.service;

import cm.batikinvest.group.config.AppProperties;
import cm.batikinvest.group.domain.RentalReservation;
import cm.batikinvest.group.domain.VehicleUnavailability;
import cm.batikinvest.group.domain.enums.NotificationStatus;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.repository.AuditLogRepository;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import cm.batikinvest.group.repository.NotificationLogRepository;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RentalReservationRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.repository.VehicleUnavailabilityRepository;
import cm.batikinvest.group.web.dto.AdminDtos;
import cm.batikinvest.group.web.dto.RequestDtos;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final CustomerRequestRepository requests;
    private final SaleOfferRepository saleOffers;
    private final RentalOfferRepository rentalOffers;
    private final ServiceOfferRepository serviceOffers;
    private final VehicleRepository vehicles;
    private final RentalReservationRepository reservations;
    private final VehicleUnavailabilityRepository unavailabilities;
    private final NotificationLogRepository notifications;
    private final AuditLogRepository auditLogs;
    private final AppProperties properties;

    public DashboardService(CustomerRequestRepository requests, SaleOfferRepository saleOffers,
                            RentalOfferRepository rentalOffers, ServiceOfferRepository serviceOffers,
                            VehicleRepository vehicles, RentalReservationRepository reservations,
                            VehicleUnavailabilityRepository unavailabilities,
                            NotificationLogRepository notifications, AuditLogRepository auditLogs,
                            AppProperties properties) {
        this.requests = requests;
        this.saleOffers = saleOffers;
        this.rentalOffers = rentalOffers;
        this.serviceOffers = serviceOffers;
        this.vehicles = vehicles;
        this.reservations = reservations;
        this.unavailabilities = unavailabilities;
        this.notifications = notifications;
        this.auditLogs = auditLogs;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public AdminDtos.Dashboard dashboard() {
        Instant now = Instant.now();
        LocalDateTime nowLocal = LocalDateTime.now();

        List<AdminDtos.CountByLabel> byStatus = Arrays.stream(RequestStatus.values())
                .map(s -> new AdminDtos.CountByLabel(s.name(), label(s.name()), requests.countByStatus(s)))
                .toList();
        List<AdminDtos.CountByLabel> byType = Arrays.stream(RequestType.values())
                .map(t -> new AdminDtos.CountByLabel(t.name(), label(t.name()), requests.countByType(t)))
                .toList();
        List<AdminDtos.CountByLabel> byService = Arrays.stream(ServiceCategory.values())
                .map(c -> new AdminDtos.CountByLabel(c.name(), label(c.name()), requests.countByServiceCategory(c)))
                .toList();

        List<AdminDtos.UpcomingRental> upcoming = reservations
                .findConfirmedStartingBetween(nowLocal, nowLocal.plusDays(30)).stream()
                .limit(10)
                .map(r -> new AdminDtos.UpcomingRental(r.getId(), r.getVehicle().label(), r.getStartAt(),
                        r.getEndAt(), r.getStatus().name(),
                        r.getRequest() == null ? null : r.getRequest().getReference()))
                .toList();

        List<RequestDtos.RequestSummary> recent = requests
                .search(null, null, null, null, null, null, null, PageRequest.of(0, 8))
                .getContent().stream()
                .map(RequestMapper::summary)
                .toList();

        Set<Long> immobilized = new LinkedHashSet<>();
        for (VehicleUnavailability u : unavailabilities.findActiveAt(nowLocal)) {
            immobilized.add(u.getVehicle().getId());
        }
        vehicles.findAll().stream()
                .filter(v -> v.getStatus() == VehicleStatus.MAINTENANCE)
                .forEach(v -> immobilized.add(v.getId()));

        return new AdminDtos.Dashboard(
                requests.count(),
                requests.countByStatus(RequestStatus.NOUVELLE),
                requests.countByAssignedToIsNullAndStatusNot(RequestStatus.TERMINEE_CLOTUREE),
                requests.countOverdue(now.minus(properties.getRequests().getFirstResponseSlaHours(), ChronoUnit.HOURS)),
                requests.countByCreatedAtAfter(now.minus(7, ChronoUnit.DAYS)),
                saleOffers.countByPublishedTrue(),
                rentalOffers.countByPublishedTrue(),
                serviceOffers.countByPublishedTrue(),
                upcoming.size(),
                vehicles.findByLastVerifiedAtBeforeOrLastVerifiedAtIsNull(
                        LocalDate.now().minusDays(30)).size(),
                immobilized.size(),
                notifications.countByStatus(NotificationStatus.ECHEC),
                byStatus, byType, byService, upcoming, recent);
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.AuditEntry> auditEntries(int page, int size) {
        return auditLogs.findAllByOrderByCreatedAtDesc(
                        PageRequest.of(Math.max(page, 0), size <= 0 ? 30 : Math.min(size, 100)))
                .getContent().stream()
                .map(a -> new AdminDtos.AuditEntry(a.getId(), a.getActor(), a.getAction(), a.getEntityType(),
                        a.getEntityId(), a.getDetails(), a.getResult(), a.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.NotificationEntry> notificationEntries() {
        return notifications.findTop50ByOrderByCreatedAtDesc().stream()
                .map(n -> new AdminDtos.NotificationEntry(n.getId(), n.getChannel().name(), n.getRecipient(),
                        n.getTemplate(), n.getRequestReference(), n.getStatus().name(), n.getErrorMessage(),
                        n.getCreatedAt()))
                .toList();
    }

    private String label(String key) {
        String lower = key.toLowerCase().replace('_', ' ');
        return lower.substring(0, 1).toUpperCase() + lower.substring(1);
    }
}
