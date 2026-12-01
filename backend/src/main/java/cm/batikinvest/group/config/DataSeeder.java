package cm.batikinvest.group.config;

import cm.batikinvest.group.domain.AppUser;
import cm.batikinvest.group.domain.CustomerRequest;
import cm.batikinvest.group.domain.RentalOffer;
import cm.batikinvest.group.domain.RentalReservation;
import cm.batikinvest.group.domain.RequestNote;
import cm.batikinvest.group.domain.RequestStatusHistory;
import cm.batikinvest.group.domain.SaleOffer;
import cm.batikinvest.group.domain.ServiceOffer;
import cm.batikinvest.group.domain.Vehicle;
import cm.batikinvest.group.domain.VehicleUnavailability;
import cm.batikinvest.group.domain.enums.ContactPreference;
import cm.batikinvest.group.domain.enums.FuelType;
import cm.batikinvest.group.domain.enums.OwnerType;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import cm.batikinvest.group.domain.enums.SaleOfferStatus;
import cm.batikinvest.group.domain.enums.ServiceCategory;
import cm.batikinvest.group.domain.enums.TransmissionType;
import cm.batikinvest.group.domain.enums.UserRole;
import cm.batikinvest.group.domain.enums.VehicleStatus;
import cm.batikinvest.group.repository.AppUserRepository;
import cm.batikinvest.group.repository.CustomerRequestRepository;
import cm.batikinvest.group.repository.RentalOfferRepository;
import cm.batikinvest.group.repository.RentalReservationRepository;
import cm.batikinvest.group.repository.RequestNoteRepository;
import cm.batikinvest.group.repository.RequestStatusHistoryRepository;
import cm.batikinvest.group.repository.SaleOfferRepository;
import cm.batikinvest.group.repository.ServiceOfferRepository;
import cm.batikinvest.group.repository.VehicleRepository;
import cm.batikinvest.group.repository.VehicleUnavailabilityRepository;
import cm.batikinvest.group.service.ReferenceGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Jeu de demonstration (profil dev uniquement, jamais active par defaut). */
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final String ADMIN_PASSWORD = "BatikAdmin2026!";
    private static final String AGENT_PASSWORD = "BatikAgent2026!";

    private final AppUserRepository users;
    private final ServiceOfferRepository serviceOffers;
    private final VehicleRepository vehicles;
    private final SaleOfferRepository saleOffers;
    private final RentalOfferRepository rentalOffers;
    private final CustomerRequestRepository requests;
    private final RequestStatusHistoryRepository history;
    private final RequestNoteRepository notes;
    private final RentalReservationRepository reservations;
    private final VehicleUnavailabilityRepository unavailabilities;
    private final PasswordEncoder passwordEncoder;
    private final ReferenceGenerator references;

    public DataSeeder(AppUserRepository users, ServiceOfferRepository serviceOffers, VehicleRepository vehicles,
                      SaleOfferRepository saleOffers, RentalOfferRepository rentalOffers,
                      CustomerRequestRepository requests, RequestStatusHistoryRepository history,
                      RequestNoteRepository notes, RentalReservationRepository reservations,
                      VehicleUnavailabilityRepository unavailabilities, PasswordEncoder passwordEncoder,
                      ReferenceGenerator references) {
        this.users = users;
        this.serviceOffers = serviceOffers;
        this.vehicles = vehicles;
        this.saleOffers = saleOffers;
        this.rentalOffers = rentalOffers;
        this.requests = requests;
        this.history = history;
        this.notes = notes;
        this.reservations = reservations;
        this.unavailabilities = unavailabilities;
        this.passwordEncoder = passwordEncoder;
        this.references = references;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            log.info("Donnees de demonstration deja presentes, seed ignore.");
            return;
        }
        seedUsers();
        ServiceOffer electricite = seedServices();
        List<Vehicle> fleet = seedVehicles();
        seedRequests(electricite, fleet);
        log.info("Donnees de demonstration Batik Invest Group chargees.");
        log.info("Admin : admin@batikinvest.cm / {} | Agents : ...@batikinvest.cm / {}", ADMIN_PASSWORD, AGENT_PASSWORD);
    }

    private void seedUsers() {
        createUser("Direction Batik Invest", "direction@batikinvest.cm", UserRole.ADMIN, ADMIN_PASSWORD);
        createUser("Admin Plateforme", "admin@batikinvest.cm", UserRole.ADMIN, ADMIN_PASSWORD);
        createUser("Agent Services", "service@batikinvest.cm", UserRole.SERVICE_AGENT, AGENT_PASSWORD);
        createUser("Agent Ventes", "ventes@batikinvest.cm", UserRole.SALES_AGENT, AGENT_PASSWORD);
        createUser("Responsable Location", "location@batikinvest.cm", UserRole.RENTAL_MANAGER, AGENT_PASSWORD);
        createUser("Editeur Contenu", "contenu@batikinvest.cm", UserRole.CONTENT_EDITOR, AGENT_PASSWORD);
    }

    private void createUser(String name, String email, UserRole role, String password) {
        AppUser user = new AppUser();
        user.setFullName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setActive(true);
        users.save(user);
    }

    private ServiceOffer seedServices() {
        List<ServiceOffer> offers = new ArrayList<>();
        offers.add(service("electricite", ServiceCategory.ELECTRICITE, "Électricité bâtiment",
                "Étude, conception, installation et sécurisation des réseaux électriques : éclairage, "
                        + "prises, climatisation, équipements et protections.",
                "L'électricité est au cœur de tout bâtiment moderne. Nous étudions les projets "
                        + "d'installation électrique, concevons, installons et sécurisons l'ensemble des "
                        + "réseaux qui alimentent un bâtiment en énergie : éclairage, prises, climatisation, "
                        + "équipements et systèmes de protection.\n"
                        + "Nous intervenons de la conception à la réalisation.\n"
                        + "Notre objectif : des installations électriques fiables, esthétiques, économiques "
                        + "et conformes aux normes en vigueur.",
                "Étude et conception des installations électriques\n"
                        + "Réalisation des plans d'implantation\n"
                        + "Plans unifilaires et multifilaires\n"
                        + "Installation des équipements électriques\n"
                        + "Domotique, éclairage intelligent et énergies renouvelables\n"
                        + "Mise aux normes, sécurité et maintenance\n"
                        + "Piquets et prises de terre (maisons, immeubles, grandes surfaces)",
                "Douala, Yaounde et environs\nDeplacements province sur etude",
                "Garantie 12 mois sur la main d'oeuvre.",
                "Devis obligatoire avant intervention. Delai de paiement selon convention.",
                "/images/services/electricite.jpg", 1));
        offers.add(service("sanitaire", ServiceCategory.SANITAIRE, "Installation sanitaire",
                "Réseaux d'alimentation en eau et d'évacuation : des installations propres, bien pensées "
                        + "et durables pour un confort quotidien.",
                "L'installation sanitaire consiste à mettre en place l'ensemble des réseaux d'alimentation "
                        + "en eau et d'évacuation dans un bâtiment, pour garantir confort, hygiène et "
                        + "durabilité.\n"
                        + "Des installations propres, bien pensées et durables, pour un confort quotidien "
                        + "sans souci.",
                "Étude et conception des réseaux sanitaires\n"
                        + "Alimentation en eau froide et en eau chaude\n"
                        + "Équipements sanitaires : WC, lavabos, douches, baignoires, éviers\n"
                        + "Évacuation des eaux usées et des eaux vannes\n"
                        + "Chauffe-eau, surpresseurs et réservoirs\n"
                        + "Dépannage, entretien et mise aux normes",
                "Douala et peripherie\nYaounde sur planification",
                "Garantie 6 mois sur les installations realisees.",
                "Le cout des materiaux est valide avec le client avant commande.",
                "/images/services/sanitaire.jpg", 2));
        offers.add(service("jardinage", ServiceCategory.JARDINAGE, "Jardinage et entretien des espaces verts",
                "Création et entretien de jardins et espaces extérieurs : un cadre de vie agréable, "
                        + "sain et valorisant.",
                "Un espace vert bien entretenu, c'est un cadre de vie agréable, sain et valorisant. Nous nous "
                        + "occupons de la création et de l'entretien de vos jardins et espaces extérieurs.\n"
                        + "Votre espace reste toujours propre, vert et accueillant, sans que vous ayez à vous "
                        + "en soucier.",
                "Création et aménagement de jardins\n"
                        + "Tonte de pelouse, taille des haies et arbustes\n"
                        + "Plantation de fleurs, arbres et plantes décoratives\n"
                        + "Nettoyage et désherbage des espaces verts\n"
                        + "Entretien régulier des villas, entreprises, hôtels et espaces publics\n"
                        + "Arrosage, fertilisation et traitement des plantes",
                "Douala, Yaounde, Kribi",
                "Reprise des plantations pendant 1 mois.",
                "Contrat d'entretien recommande pour les grands espaces.",
                "/images/services/jardinage.jpg", 3));
        offers.add(service("peinture", ServiceCategory.PEINTURE, "Peinture en bâtiment",
                "Peinture intérieure et extérieure, ravalement de façades et finitions décoratives : "
                        + "protéger les surfaces et valoriser votre espace.",
                "La peinture est la touche finale qui donne vie et caractère à un bâtiment, à une maison. "
                        + "Elle protège les surfaces tout en apportant esthétique, propreté et valeur à votre "
                        + "espace.\n"
                        + "Un travail soigné, propre et fini dans les délais, pour un résultat qui valorise "
                        + "votre bâtiment.",
                "Peinture intérieure des maisons, appartements, bureaux et grandes surfaces\n"
                        + "Peinture extérieure et ravalement de façades\n"
                        + "Préparation des supports : enduit, ponçage, traitement anti-humidité\n"
                        + "Peinture décorative, effets spéciaux et revêtements muraux\n"
                        + "Entrepôts, centres commerciaux, écoles, hôpitaux\n"
                        + "Peintures de qualité, durables et adaptées à chaque surface",
                "Douala et environs",
                "Garantie 6 mois sur les travaux de peinture.",
                "Le delai depend de la surface et des conditions meteorologiques.",
                "/images/services/peinture.jpg", 4));
        serviceOffers.saveAll(offers);
        return offers.get(0);
    }

    private ServiceOffer service(String slug, ServiceCategory category, String title, String shortDescription,
                                 String description, String benefits, String zones, String warranty,
                                 String conditions, String image, int order) {
        ServiceOffer offer = new ServiceOffer();
        offer.setSlug(slug);
        offer.setCategory(category);
        offer.setTitle(title);
        offer.setShortDescription(shortDescription);
        offer.setDescription(description);
        offer.setBenefits(benefits);
        offer.setInterventionZones(zones);
        offer.setWarranty(warranty);
        offer.setConditions(conditions);
        offer.setImageUrl(image);
        offer.setDisplayOrder(order);
        offer.setPublished(true);
        return offer;
    }

    private List<Vehicle> seedVehicles() {
        Vehicle rav4 = vehicle("VH-2026-RAV4", "Toyota", "RAV4", 2021, 45000, FuelType.ESSENCE,
                TransmissionType.AUTOMATIQUE, 5, "SUV familial fiable, entretien a jour, climatisation et "
                        + "camera de recul. Ideal pour la ville comme pour les pistes.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/suv.jpg");
        Vehicle tucson = vehicle("VH-2026-TUCS", "Hyundai", "Tucson", 2019, 78000, FuelType.DIESEL,
                TransmissionType.AUTOMATIQUE, 5, "SUV diesel economique, tres bon etat general, "
                        + "pneus neufs et revision complete effectuee.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/suv2.jpg");
        Vehicle c200 = vehicle("VH-2026-C200", "Mercedes-Benz", "C200", 2018, 92000, FuelType.ESSENCE,
                TransmissionType.AUTOMATIQUE, 5, "Berline executive, interieur cuir, historique d'entretien "
                        + "disponible. Prix communique apres expertise.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/sedan.jpg");
        Vehicle corolla = vehicle("VH-2026-CORO", "Toyota", "Corolla", 2020, 61000, FuelType.ESSENCE,
                TransmissionType.AUTOMATIQUE, 5, "Berline compacte confortable, faible consommation, "
                        + "parfaite pour les deplacements professionnels.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/sedan2.jpg");
        Vehicle hiace = vehicle("VH-2026-HIAC", "Toyota", "Hiace", 2019, 134000, FuelType.DIESEL,
                TransmissionType.MANUELLE, 14, "Minibus 14 places avec chauffeur, climatisation, "
                        + "ideal pour les groupes et transferts.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/van.jpg");
        Vehicle sportage = vehicle("VH-2026-SPRT", "Kia", "Sportage", 2022, 28000, FuelType.ESSENCE,
                TransmissionType.AUTOMATIQUE, 5, "SUV recent toute option, boite automatique, "
                        + "carplay et caméra 360.",
                VehicleStatus.DISPONIBLE, "/images/vehicles/suv3.jpg");

        vehicles.saveAll(List.of(rav4, tucson, c200, corolla, hiace, sportage));

        saleOffer(rav4, new BigDecimal("18500000"), false, SaleOfferStatus.DISPONIBLE, true);
        saleOffer(tucson, new BigDecimal("12900000"), false, SaleOfferStatus.DISPONIBLE, true);
        saleOffer(c200, null, true, SaleOfferStatus.DISPONIBLE, true);

        rentalOffer(corolla, new BigDecimal("35000"), new BigDecimal("210000"), new BigDecimal("750000"),
                new BigDecimal("200000"), 2, 250, false, "Douala - Akwa", true);
        rentalOffer(hiace, new BigDecimal("55000"), new BigDecimal("330000"), new BigDecimal("1100000"),
                new BigDecimal("300000"), 1, 200, true, "Douala - Bonaberi", true);
        rentalOffer(sportage, new BigDecimal("45000"), new BigDecimal("270000"), new BigDecimal("900000"),
                new BigDecimal("250000"), 2, 300, false, "Douala - Bonapriso", true);

        return List.of(rav4, tucson, c200, corolla, hiace, sportage);
    }

    private Vehicle vehicle(String reference, String brand, String model, int year, int mileage, FuelType fuel,
                            TransmissionType transmission, int seats, String description, VehicleStatus status,
                            String image) {
        Vehicle vehicle = new Vehicle();
        vehicle.setInternalReference(reference);
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setYear(year);
        vehicle.setMileageKm(mileage);
        vehicle.setFuel(fuel);
        vehicle.setTransmission(transmission);
        vehicle.setSeats(seats);
        vehicle.setDescription(description);
        vehicle.setOwnerType(OwnerType.PROPRE);
        vehicle.setStatus(status);
        vehicle.setLastVerifiedAt(LocalDate.now().minusDays(5));
        vehicle.setLocation("Douala");
        vehicle.setImageUrls(List.of(image));
        return vehicle;
    }

    private void saleOffer(Vehicle vehicle, BigDecimal price, boolean onRequest, SaleOfferStatus status,
                           boolean published) {
        SaleOffer offer = new SaleOffer();
        offer.setVehicle(vehicle);
        offer.setPriceAmount(price);
        offer.setPriceOnRequest(onRequest);
        offer.setCurrency("XAF");
        offer.setStatus(status);
        offer.setPublished(published);
        offer.setPublishedAt(published ? Instant.now() : null);
        offer.setValidUntil(LocalDate.now().plusMonths(2));
        offer.setConditions("Prix TTC, carte grise et transfert en sus. Visite et essai sur rendez-vous. "
                + "Aucune reservation ferme sans confirmation ecrite de Batik Invest Group.");
        saleOffers.save(offer);
    }

    private void rentalOffer(Vehicle vehicle, BigDecimal daily, BigDecimal weekly, BigDecimal monthly,
                             BigDecimal deposit, int minDays, int kmIncluded, boolean withDriver, String zone,
                             boolean published) {
        RentalOffer offer = new RentalOffer();
        offer.setVehicle(vehicle);
        offer.setDailyRate(daily);
        offer.setWeeklyRate(weekly);
        offer.setMonthlyRate(monthly);
        offer.setCurrency("XAF");
        offer.setDepositAmount(deposit);
        offer.setMinDurationDays(minDays);
        offer.setKmIncluded(kmIncluded);
        offer.setWithDriverAvailable(withDriver);
        offer.setPickupZone(zone);
        offer.setConditions("Caution restituee apres etat des lieux. Carburant a la charge du locataire. "
                + "La disponibilite affichee est indicative jusqu'a confirmation ecrite.");
        offer.setValidUntil(LocalDate.now().plusMonths(2));
        offer.setPublished(published);
        rentalOffers.save(offer);
    }

    private void seedRequests(ServiceOffer electricite, List<Vehicle> fleet) {
        AppUser serviceAgent = users.findByEmailIgnoreCase("service@batikinvest.cm").orElse(null);
        AppUser rentalManager = users.findByEmailIgnoreCase("location@batikinvest.cm").orElse(null);

        CustomerRequest service = new CustomerRequest();
        service.setReference(references.next(RequestType.SERVICE));
        service.setType(RequestType.SERVICE);
        service.setFullName("Aline Ngo Bassong");
        service.setPhone("+237677123456");
        service.setEmail("aline.ngo@example.cm");
        service.setContactPreference(ContactPreference.WHATSAPP);
        service.setMessage("Nous avons des coupures repetees dans la maison. Merci de passer verifier le tableau "
                + "et les disjoncteurs.");
        service.setCity("Douala");
        service.setDistrict("Makepe");
        service.setServiceOffer(electricite);
        service.setServiceCategory(ServiceCategory.ELECTRICITE);
        service.setSnapshotLabel(electricite.getTitle());
        service.setSnapshotConditions(electricite.getConditions());
        service.setSnapshotCurrency("XAF");
        service.setPriority(RequestPriority.ELEVE);
        service.setStatus(RequestStatus.NOUVELLE);
        service.setConsentVersion("2026-01");
        service.setSourcePage("/services/electricite");
        requests.save(service);
        history.save(historyEntry(service, null, RequestStatus.NOUVELLE, "CLIENT_WEB",
                "Demande enregistree depuis le site public", true));

        CustomerRequest rental = new CustomerRequest();
        rental.setReference(references.next(RequestType.VEHICULE_LOCATION));
        rental.setType(RequestType.VEHICULE_LOCATION);
        rental.setFullName("Patrick Mbarga");
        rental.setPhone("+237699887766");
        rental.setEmail("patrick.mbarga@example.cm");
        rental.setContactPreference(ContactPreference.TELEPHONE);
        rental.setMessage("Location pour un deplacement professionnel de trois jours avec chauffeur.");
        rental.setCity("Douala");
        rental.setDistrict("Bonapriso");
        rental.setVehicle(fleet.get(3));
        rental.setRentalOffer(rentalOffers.findByVehicleId(fleet.get(3).getId()).orElse(null));
        rental.setDesiredStart(LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0));
        rental.setDesiredEnd(LocalDateTime.now().plusDays(5).withHour(18).withMinute(0).withSecond(0).withNano(0));
        rental.setWithDriver(true);
        rental.setSnapshotPriceAmount(new BigDecimal("35000"));
        rental.setSnapshotCurrency("XAF");
        rental.setSnapshotLabel(fleet.get(3).label() + " - location");
        rental.setSnapshotConditions("Caution 200 000 XAF, 250 km inclus par jour.");
        rental.setPriority(RequestPriority.NORMAL);
        rental.setStatus(RequestStatus.EN_COURS);
        rental.setAssignedTo(rentalManager);
        rental.setFirstResponseAt(Instant.now().minusSeconds(3600));
        rental.setConsentVersion("2026-01");
        rental.setSourcePage("/location");
        requests.save(rental);
        history.save(historyEntry(rental, null, RequestStatus.NOUVELLE, "CLIENT_WEB",
                "Demande enregistree depuis le site public", true));
        history.save(historyEntry(rental, RequestStatus.NOUVELLE, RequestStatus.EN_COURS,
                rentalManager == null ? "SYSTEME" : rentalManager.getEmail(),
                "Dossier pris en charge, verification du calendrier", true));
        RequestNote note = new RequestNote();
        note.setRequest(rental);
        note.setAuthorName(rentalManager == null ? "SYSTEME" : rentalManager.getFullName());
        note.setBody("Client connu, prevoir le chauffeur pour le depart de 9h.");
        note.setInternal(true);
        notes.save(note);

        RentalReservation reservation = new RentalReservation();
        reservation.setVehicle(fleet.get(3));
        reservation.setRentalOffer(rental.getRentalOffer());
        reservation.setRequest(rental);
        reservation.setStartAt(rental.getDesiredStart());
        reservation.setEndAt(rental.getDesiredEnd());
        reservation.setStatus(ReservationStatus.CONFIRMEE);
        reservation.setAgreedPriceAmount(new BigDecimal("140000"));
        reservation.setCurrency("XAF");
        reservation.setCreatedByName(rentalManager == null ? "SYSTEME" : rentalManager.getFullName());
        reservation.setNotes("Confirmee par telephone puis par email.");
        reservations.save(reservation);

        VehicleUnavailability block = new VehicleUnavailability();
        block.setVehicle(fleet.get(4));
        block.setStartAt(LocalDateTime.now().plusDays(10).withHour(8).withMinute(0).withSecond(0).withNano(0));
        block.setEndAt(LocalDateTime.now().plusDays(12).withHour(18).withMinute(0).withSecond(0).withNano(0));
        block.setReason("Revision et controle technique");
        block.setCreatedByName("SYSTEME");
        unavailabilities.save(block);

        CustomerRequest sale = new CustomerRequest();
        sale.setReference(references.next(RequestType.VEHICULE_VENTE));
        sale.setType(RequestType.VEHICULE_VENTE);
        sale.setFullName("Sandrine Ewane");
        sale.setPhone("+237655443322");
        sale.setEmail("sandrine.ewane@example.cm");
        sale.setContactPreference(ContactPreference.EMAIL);
        sale.setMessage("Interessee par le RAV4, possible de venir l'essayer samedi ?");
        sale.setCity("Yaounde");
        sale.setVehicle(fleet.get(0));
        sale.setSaleOffer(saleOffers.findByVehicleId(fleet.get(0).getId()).orElse(null));
        sale.setSnapshotPriceAmount(new BigDecimal("18500000"));
        sale.setSnapshotCurrency("XAF");
        sale.setSnapshotLabel(fleet.get(0).label());
        sale.setSnapshotConditions("Prix TTC, carte grise en sus.");
        sale.setPriority(RequestPriority.NORMAL);
        sale.setStatus(RequestStatus.DEVIS_TRANSMIS);
        sale.setAssignedTo(serviceAgent);
        sale.setFirstResponseAt(Instant.now().minusSeconds(7200));
        sale.setConsentVersion("2026-01");
        sale.setSourcePage("/vente");
        requests.save(sale);
        history.save(historyEntry(sale, null, RequestStatus.NOUVELLE, "CLIENT_WEB",
                "Demande enregistree depuis le site public", true));
        history.save(historyEntry(sale, RequestStatus.NOUVELLE, RequestStatus.DEVIS_TRANSMIS,
                serviceAgent == null ? "SYSTEME" : serviceAgent.getEmail(),
                "Fiche technique et prix transmis par email", true));
    }

    private RequestStatusHistory historyEntry(CustomerRequest request, RequestStatus from, RequestStatus to,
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
}
