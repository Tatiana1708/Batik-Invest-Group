package cm.batikinvest.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import cm.batikinvest.group.domain.enums.SaleOfferStatus;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RequestStatusHistoryRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.web.dto.CatalogDtos;
import cm.batikinvest.group.web.dto.RequestDtos;
import cm.batikinvest.group.web.dto.ReservationDtos;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class BusinessRulesIntegrationTest {

    @Autowired
    private CustomerRequestService requestService;
    @Autowired
    private CatalogAdminService catalogAdmin;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private CatalogService catalogService;
    @Autowired
    private ServiceOfferRepository serviceOffers;
    @Autowired
    private VehicleRepository vehicles;
    @Autowired
    private SaleOfferRepository saleOffers;
    @Autowired
    private RentalOfferRepository rentalOffers;
    @Autowired
    private CustomerRequestRepository requests;
    @Autowired
    private RequestStatusHistoryRepository history;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private ServiceOffer publishedService() {
        ServiceOffer offer = new ServiceOffer();
        offer.setSlug("test-electricite");
        offer.setCategory(ServiceCategory.ELECTRICITE);
        offer.setTitle("Depannage electrique");
        offer.setShortDescription("Intervention rapide");
        offer.setDescription("Verification complete du tableau et mise en securite.");
        offer.setConditions("Devis prealable obligatoire.");
        offer.setPublished(true);
        return serviceOffers.save(offer);
    }

    private Vehicle availableVehicle(String reference) {
        Vehicle vehicle = new Vehicle();
        vehicle.setInternalReference(reference);
        vehicle.setBrand("Toyota");
        vehicle.setModel("Corolla");
        vehicle.setYear(2020);
        vehicle.setStatus(VehicleStatus.DISPONIBLE);
        return vehicles.save(vehicle);
    }

    @Test
    void requestIsCreatedWithSnapshotAndPublicReference() {
        ServiceOffer offer = publishedService();

        RequestDtos.CreatedRequest created = requestService.create(new RequestDtos.CreateRequest(
                RequestType.SERVICE, "Aline Ngo", "+237677000111", "aline@example.cm", null,
                "Tableau qui disjoncte", offer.getId(), null, null, null, "Douala", "Makepe",
                null, null, null, null, null, null, null, "/services/electricite", "2026-01", null),
                "127.0.0.1");

        assertThat(created.reference()).startsWith("BIG-SRV-");
        assertThat(created.status()).isEqualTo(RequestStatus.NOUVELLE);
        assertThat(created.possibleDuplicates()).isEmpty();

        var saved = requests.findByReference(created.reference()).orElseThrow();
        assertThat(saved.getSnapshotLabel()).isEqualTo("Depannage electrique");
        assertThat(saved.getSnapshotConditions()).isEqualTo("Devis prealable obligatoire.");
        assertThat(saved.getServiceCategory()).isEqualTo(ServiceCategory.ELECTRICITE);
        assertThat(history.findByRequestIdOrderByCreatedAtDesc(saved.getId())).hasSize(1);
    }

    @Test
    void duplicatePhoneIsReportedWithoutBlockingTheRequest() {
        ServiceOffer offer = publishedService();
        RequestDtos.CreateRequest body = new RequestDtos.CreateRequest(
                RequestType.SERVICE, "Aline Ngo", "+237677000222", null, null,
                "Fuite sous l'evier", offer.getId(), null, null, null, "Douala", "Bonapriso",
                null, null, null, null, null, null, null, "/services/sanitaire", "2026-01", null);

        RequestDtos.CreatedRequest first = requestService.create(body, "127.0.0.1");
        RequestDtos.CreatedRequest second = requestService.create(body, "127.0.0.2");

        assertThat(second.possibleDuplicates()).contains(first.reference());
        assertThat(second.reference()).isNotEqualTo(first.reference());
    }

    @Test
    void soldVehicleCannotStayPublished() {
        Vehicle vehicle = availableVehicle("TEST-VH-1");

        SaleOffer offer = new SaleOffer();
        offer.setVehicle(vehicle);
        offer.setPriceAmount(new BigDecimal("9000000"));
        offer.setStatus(SaleOfferStatus.DISPONIBLE);
        saleOffers.save(offer);

        catalogAdmin.publishSaleOffer(vehicle.getId(), true);
        assertThat(saleOffers.findByVehicleId(vehicle.getId()).orElseThrow().isPublished()).isTrue();

        catalogAdmin.updateVehicleStatus(vehicle.getId(), VehicleStatus.VENDU);

        SaleOffer after = saleOffers.findByVehicleId(vehicle.getId()).orElseThrow();
        assertThat(after.isPublished()).isFalse();

        assertThatThrownBy(() -> catalogAdmin.publishSaleOffer(vehicle.getId(), true))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("disponible");
    }

    @Test
    void draftOfferCannotBePublishedEvenWithAvailableVehicle() {
        Vehicle vehicle = availableVehicle("TEST-VH-2");

        SaleOffer offer = new SaleOffer();
        offer.setVehicle(vehicle);
        offer.setPriceAmount(new BigDecimal("15000000"));
        offer.setStatus(SaleOfferStatus.BROUILLON);
        saleOffers.save(offer);

        assertThatThrownBy(() -> catalogAdmin.publishSaleOffer(vehicle.getId(), true))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("disponible");
    }

    @Test
    void overlappingConfirmedRentalIsBlockedUnlessAdminOverrides() {
        Vehicle vehicle = availableVehicle("TEST-VH-3");

        LocalDateTime start = LocalDateTime.now().plusDays(10).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(3);

        Long firstId = reservationService.create(new ReservationDtos.CreateReservation(
                vehicle.getId(), null, null, start, end, null, null, null)).id();

        authenticate("admin@batikinvest.cm", "ADMIN");
        reservationService.updateStatus(firstId, new ReservationDtos.UpdateStatus(
                ReservationStatus.CONFIRMEE, null, null, null));

        Long secondId = reservationService.create(new ReservationDtos.CreateReservation(
                vehicle.getId(), null, null, start.plusHours(6), end.plusHours(4), null, null, null)).id();

        assertThatThrownBy(() -> reservationService.updateStatus(secondId,
                new ReservationDtos.UpdateStatus(ReservationStatus.CONFIRMEE, null, null, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("deja engage");

        authenticate("location@batikinvest.cm", "RENTAL_MANAGER");
        assertThatThrownBy(() -> reservationService.updateStatus(secondId,
                new ReservationDtos.UpdateStatus(ReservationStatus.CONFIRMEE, null, "Test", null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("administrateur");

        authenticate("admin@batikinvest.cm", "ADMIN");
        ReservationDtos.ReservationDto overridden = reservationService.updateStatus(secondId,
                new ReservationDtos.UpdateStatus(ReservationStatus.CONFIRMEE, "Derogation test",
                        "Vehicule de remplacement valide", null));
        assertThat(overridden.status()).isEqualTo(ReservationStatus.CONFIRMEE);
        assertThat(overridden.overrideReason()).isNotBlank();
        assertThat(overridden.conflicts()).isNotEmpty();
    }

    @Test
    void availabilityIsIndicativeAndReportsConflicts() {
        Vehicle vehicle = availableVehicle("TEST-VH-4");

        RentalOffer offer = new RentalOffer();
        offer.setVehicle(vehicle);
        offer.setDailyRate(new BigDecimal("30000"));
        offer.setCurrency("XAF");
        offer.setPublished(true);
        rentalOffers.save(offer);

        LocalDateTime start = LocalDateTime.now().plusDays(20).withHour(8).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(2);

        Long reservationId = reservationService.create(new ReservationDtos.CreateReservation(
                vehicle.getId(), offer.getId(), null, start, end, null, null, null)).id();
        authenticate("admin@batikinvest.cm", "ADMIN");
        reservationService.updateStatus(reservationId, new ReservationDtos.UpdateStatus(
                ReservationStatus.CONFIRMEE, null, null, null));

        CatalogDtos.AvailabilityResponse response = catalogService.checkAvailability(
                offer.getId(), start.plusHours(1), end.minusHours(1));

        assertThat(response.available()).isFalse();
        assertThat(response.conflicts()).isNotEmpty();
        assertThat(response.estimatedTotal()).isNotNull();
    }

    private void authenticate(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
