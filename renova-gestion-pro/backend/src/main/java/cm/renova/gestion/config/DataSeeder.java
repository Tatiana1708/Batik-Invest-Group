package cm.renova.gestion.config;

import cm.renova.gestion.domain.AppUser;
import cm.renova.gestion.domain.Article;
import cm.renova.gestion.domain.CompanySettings;
import cm.renova.gestion.domain.Employee;
import cm.renova.gestion.domain.Party;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.ProjectBudgetLine;
import cm.renova.gestion.domain.ProjectCost;
import cm.renova.gestion.domain.ProjectProgress;
import cm.renova.gestion.domain.StockMovement;
import cm.renova.gestion.domain.TreasuryAccount;
import cm.renova.gestion.domain.enums.CostCategory;
import cm.renova.gestion.domain.enums.EmployeeStatus;
import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.domain.enums.ProjectStatus;
import cm.renova.gestion.domain.enums.StockMovementType;
import cm.renova.gestion.domain.enums.TreasuryAccountType;
import cm.renova.gestion.domain.enums.UserRole;
import cm.renova.gestion.repository.AppUserRepository;
import cm.renova.gestion.repository.ArticleRepository;
import cm.renova.gestion.repository.CompanySettingsRepository;
import cm.renova.gestion.repository.EmployeeRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.ProjectCostRepository;
import cm.renova.gestion.repository.ProjectProgressRepository;
import cm.renova.gestion.repository.ProjectRepository;
import cm.renova.gestion.repository.StockMovementRepository;
import cm.renova.gestion.repository.TreasuryAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Demo idempotente : ne s'execute que si aucun compte n'existe. Aucune donnee reelle
 * n'est inventee (TVA, paie, SYSCOHADA restent a valider par le comptable).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    static final String DEMO_PASSWORD = "Renova2026!";

    private final AppUserRepository userRepository;
    private final CompanySettingsRepository settingsRepository;
    private final PartyRepository partyRepository;
    private final ArticleRepository articleRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TreasuryAccountRepository treasuryAccountRepository;
    private final ProjectRepository projectRepository;
    private final ProjectCostRepository projectCostRepository;
    private final ProjectProgressRepository projectProgressRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedSettings();
        if (userRepository.count() > 0) {
            log.info("Donnees deja presentes, seed ignore.");
            return;
        }
        seedUsers();
        seedParties();
        seedArticles();
        seedTreasury();
        seedTeam();
        seedProject();
        log.info("Jeu de demonstration RENOVA GESTION PRO cree (mot de passe : " + DEMO_PASSWORD + ").");
    }

    private void seedSettings() {
        if (settingsRepository.count() > 0) {
            return;
        }
        CompanySettings settings = new CompanySettings();
        settings.setCompanyName("RENOVA GESTION PRO");
        settings.setAddress("Douala, Cameroun");
        settings.setPhone("+237 6 00 00 00 00");
        settings.setEmail("contact@renova-gestion.cm");
        settings.setTaxId("A completer");
        settings.setCurrency("XAF");
        settings.setDefaultVatRate(new BigDecimal("19.25"));
        settings.setVatEnabled(false);
        settings.setInvoiceFooter("TVA et mentions legales a valider par le comptable.");
        settings.setBankDetails("Coordonnees bancaires a completer");
        settingsRepository.save(settings);
    }

    private void seedUsers() {
        List<AppUser> users = List.of(
                user("admin", "Administrateur RENOVA", UserRole.ADMIN, "admin@renova-gestion.cm"),
                user("direction", "Direction RENOVA", UserRole.DIRECTION, "direction@renova-gestion.cm"),
                user("commercial", "Service commercial", UserRole.COMMERCIAL, "commercial@renova-gestion.cm"),
                user("comptable", "Comptabilite RENOVA", UserRole.COMPTABLE, "compta@renova-gestion.cm"),
                user("chantier", "Chef de chantier", UserRole.CHEF_CHANTIER, "chantier@renova-gestion.cm"),
                user("atelier", "Responsable atelier", UserRole.ATELIER, "atelier@renova-gestion.cm"),
                user("rh", "Ressources humaines", UserRole.RH, "rh@renova-gestion.cm"),
                user("employe", "Employe RENOVA", UserRole.EMPLOYE, "employe@renova-gestion.cm"));
        userRepository.saveAll(users);
    }

    private AppUser user(String username, String fullName, UserRole role, String email) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    private void seedParties() {
        if (partyRepository.count() > 0) {
            return;
        }
        partyRepository.saveAll(List.of(
                party("CLI-2026-0001", PartyType.CLIENT, "Residence Les Palmiers", "+237 6 55 01 02 03",
                        "contact@lespalmiers.cm", "Bonapriso, Douala", new BigDecimal("5000000")),
                party("CLI-2026-0002", PartyType.CLIENT, "Hotel Sawa", "+237 6 77 04 05 06",
                        "achats@hotelsawa.cm", "Akwa, Douala", new BigDecimal("3000000")),
                party("CLI-2026-0003", PartyType.CLIENT, "Bureau Etudes Delta", "+237 6 99 07 08 09",
                        "info@delta-etudes.cm", "Bonaberi, Douala", new BigDecimal("1500000")),
                party("FOU-2026-0001", PartyType.FOURNISSEUR, "Quincaillerie Centrale", "+237 6 33 10 11 12",
                        "ventes@quincaillerie.cm", "Marche Mboppi, Douala", BigDecimal.ZERO),
                party("FOU-2026-0002", PartyType.FOURNISSEUR, "Peintures du Littoral", "+237 6 44 13 14 15",
                        "commandes@peintures-littoral.cm", "Zone industrielle, Douala", BigDecimal.ZERO)));
    }

    private Party party(String code, PartyType type, String name, String phone, String email,
                        String address, BigDecimal creditLimit) {
        Party party = new Party();
        party.setCode(code);
        party.setType(type);
        party.setName(name);
        party.setPhone(phone);
        party.setEmail(email);
        party.setAddress(address);
        party.setCreditLimit(creditLimit);
        party.setActive(true);
        return party;
    }

    private void seedArticles() {
        if (articleRepository.count() > 0) {
            return;
        }
        List<Article> articles = List.of(
                article("ART-0001", "Peinture acrylique blanche 20L", "Peinture", "SEAU",
                        new BigDecimal("32000"), new BigDecimal("45000"), new BigDecimal("60"), new BigDecimal("5")),
                article("ART-0002", "Enduit de lissage 25kg", "Preparation", "SAC",
                        new BigDecimal("9500"), new BigDecimal("14000"), new BigDecimal("80"), new BigDecimal("10")),
                article("ART-0003", "Membrane d'etancheite 10m2", "Etancheite", "ROULEAU",
                        new BigDecimal("48000"), new BigDecimal("68000"), new BigDecimal("24"), new BigDecimal("4")),
                article("ART-0004", "Resine epoxy 5kg", "Resine", "KIT",
                        new BigDecimal("55000"), new BigDecimal("78000"), new BigDecimal("15"), new BigDecimal("3")),
                article("ART-0005", "Rouleau laque 25cm", "Outillage", "UN",
                        new BigDecimal("2500"), new BigDecimal("4000"), new BigDecimal("120"), new BigDecimal("12")),
                article("ART-0006", "Panneau MDF 18mm 244x122", "CNC", "PAN",
                        new BigDecimal("21000"), new BigDecimal("30000"), new BigDecimal("36"), new BigDecimal("6")));
        articleRepository.saveAll(articles);
        for (Article article : articles) {
            StockMovement movement = new StockMovement();
            movement.setArticle(article);
            movement.setType(StockMovementType.ENTREE);
            movement.setQuantity(new BigDecimal("40"));
            movement.setUnitCost(article.getPurchasePrice());
            movement.setReason("Stock initial de demonstration");
            movement.setReference("STOCK-INIT");
            movement.setMovementDate(LocalDate.now().minusDays(20));
            stockMovementRepository.save(movement);
        }
    }

    private Article article(String code, String name, String category, String unit, BigDecimal purchase,
                            BigDecimal sale, BigDecimal vat, BigDecimal minStock) {
        Article article = new Article();
        article.setCode(code);
        article.setName(name);
        article.setCategory(category);
        article.setUnit(unit);
        article.setPurchasePrice(purchase);
        article.setSalePrice(sale);
        article.setVatRate(vat);
        article.setMinStock(minStock);
        article.setActive(true);
        return article;
    }

    private void seedTreasury() {
        if (treasuryAccountRepository.count() > 0) {
            return;
        }
        treasuryAccountRepository.saveAll(List.of(
                account("Caisse principale", TreasuryAccountType.CAISSE, new BigDecimal("750000")),
                account("Banque - compte courant", TreasuryAccountType.BANQUE, new BigDecimal("4500000")),
                account("Mobile Money", TreasuryAccountType.MOBILE_MONEY, new BigDecimal("250000"))));
    }

    private TreasuryAccount account(String name, TreasuryAccountType type, BigDecimal opening) {
        TreasuryAccount account = new TreasuryAccount();
        account.setName(name);
        account.setType(type);
        account.setCurrency("XAF");
        account.setOpeningBalance(opening);
        account.setActive(true);
        return account;
    }

    private void seedTeam() {
        if (employeeRepository.count() > 0) {
            return;
        }
        employeeRepository.saveAll(List.of(
                employee("EMP-0001", "Jean Mbappe", "Chef d'equipe peinture", new BigDecimal("180000")),
                employee("EMP-0002", "Alice Ngo Bassong", "Technicienne etancheite", new BigDecimal("200000")),
                employee("EMP-0003", "Paul Tchoumi", "Operateur CNC", new BigDecimal("220000"))));
    }

    private Employee employee(String code, String name, String position, BigDecimal salary) {
        Employee employee = new Employee();
        employee.setCode(code);
        employee.setFullName(name);
        employee.setPosition(position);
        employee.setHireDate(LocalDate.now().minusYears(1));
        employee.setContractSalary(salary);
        employee.setStatus(EmployeeStatus.ACTIF);
        return employee;
    }

    private void seedProject() {
        if (projectRepository.count() > 0) {
            return;
        }
        Party client = partyRepository.findByTypeOrderByNameAsc(PartyType.CLIENT).stream().findFirst().orElse(null);
        Project project = new Project();
        project.setCode("CHA-2026-0001");
        project.setName("Residence Les Palmiers - Peinture et etancheite");
        project.setClient(client);
        project.setLocation("Bonapriso, Douala");
        project.setManagerName("Chef de chantier RENOVA");
        project.setStartDate(LocalDate.now().minusDays(30));
        project.setEndDate(LocalDate.now().plusDays(45));
        project.setStatus(ProjectStatus.EN_COURS);
        project.setDescription("Reprise des facades, etancheite des terrasses et finitions interieures.");
        project.setProgressPercent(new BigDecimal("35"));
        project.addBudgetLine(budget(CostCategory.MATERIAUX, "Peintures et enduits", new BigDecimal("1800000")));
        project.addBudgetLine(budget(CostCategory.MAIN_OEUVRE, "Equipes de peinture", new BigDecimal("1200000")));
        project.addBudgetLine(budget(CostCategory.SOUS_TRAITANCE, "Etancheite terrasse", new BigDecimal("900000")));
        projectRepository.save(project);

        ProjectCost cost = new ProjectCost();
        cost.setProject(project);
        cost.setCategory(CostCategory.MATERIAUX);
        cost.setLabel("Approvisionnement peinture");
        cost.setAmount(new BigDecimal("320000"));
        cost.setCostDate(LocalDate.now().minusDays(10));
        cost.setReference("BL-2026-0007");
        cost.setOrigin("MANUEL");
        projectCostRepository.save(cost);

        ProjectProgress progress = new ProjectProgress();
        progress.setProject(project);
        progress.setProgressPercent(new BigDecimal("35"));
        progress.setNote("Facades ouest terminees, terrasses en cours.");
        progress.setReportedOn(LocalDate.now().minusDays(2));
        progress.setReportedBy("chef de chantier");
        projectProgressRepository.save(progress);
        projectRepository.save(project);
    }

    private ProjectBudgetLine budget(CostCategory category, String label, BigDecimal amount) {
        ProjectBudgetLine line = new ProjectBudgetLine();
        line.setCategory(category);
        line.setLabel(label);
        line.setPlannedAmount(amount);
        return line;
    }
}
