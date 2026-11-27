package cm.renova.gestion.service;

import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.TrainingSession;
import cm.renova.gestion.domain.enums.DocumentStatus;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.domain.enums.ProductionStatus;
import cm.renova.gestion.domain.enums.TrainingStatus;
import cm.renova.gestion.domain.enums.TreasuryDirection;
import cm.renova.gestion.repository.CommercialDocumentRepository;
import cm.renova.gestion.repository.EmployeeRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.PaymentRepository;
import cm.renova.gestion.repository.ProductionOrderRepository;
import cm.renova.gestion.repository.TrainingSessionRepository;
import cm.renova.gestion.repository.TreasuryEntryRepository;
import cm.renova.gestion.web.dto.CatalogDtos;
import cm.renova.gestion.web.dto.DashboardDtos;
import cm.renova.gestion.web.dto.ProjectDtos;
import cm.renova.gestion.web.dto.TreasuryDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * DAS-01/02/04 : une definition unique par indicateur, reutilisee par les rapports.
 * Les regles de calcul sont celles de 7.2 (factures validees, depenses de tresorerie, marge chantier).
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final List<DocumentStatus> RECOGNIZED_SALES = List.of(DocumentStatus.ISSUED,
            DocumentStatus.PARTIALLY_PAID, DocumentStatus.PAID);
    private static final List<DocumentStatus> OPEN_INVOICES = List.of(DocumentStatus.ISSUED,
            DocumentStatus.PARTIALLY_PAID);

    private final CommercialDocumentRepository documentRepository;
    private final PaymentRepository paymentRepository;
    private final TreasuryEntryRepository treasuryEntryRepository;
    private final ProductionOrderRepository productionOrderRepository;
    private final TrainingSessionRepository sessionRepository;
    private final EmployeeRepository employeeRepository;
    private final PartyRepository partyRepository;
    private final ProjectService projectService;
    private final TreasuryService treasuryService;
    private final StockService stockService;
    private final ProductionService productionService;

    @Transactional(readOnly = true)
    public DashboardDtos.DashboardDto build(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now();
        LocalDate periodFrom = from == null ? today.withDayOfMonth(1) : from;
        LocalDate periodTo = to == null ? today : to;

        BigDecimal salesPeriod = Money.round(Money.nz(documentRepository.sumTotal(DocumentType.FACTURE,
                RECOGNIZED_SALES, periodFrom, periodTo)));
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.with(TemporalAdjusters.lastDayOfMonth());
        BigDecimal salesMonth = Money.round(Money.nz(documentRepository.sumTotal(DocumentType.FACTURE,
                RECOGNIZED_SALES, monthStart, monthEnd)));
        LocalDate previousStart = monthStart.minusMonths(1).withDayOfMonth(1);
        LocalDate previousEnd = previousStart.with(TemporalAdjusters.lastDayOfMonth());
        BigDecimal salesPrevious = Money.round(Money.nz(documentRepository.sumTotal(DocumentType.FACTURE,
                RECOGNIZED_SALES, previousStart, previousEnd)));

        List<CommercialDocument> openInvoices = documentRepository.findByTypeAndStatusIn(DocumentType.FACTURE,
                OPEN_INVOICES);
        BigDecimal receivables = BigDecimal.ZERO;
        for (CommercialDocument invoice : openInvoices) {
            receivables = receivables.add(Money.nz(invoice.getTotal())
                    .subtract(Money.nz(paymentRepository.sumByInvoice(invoice.getId()))));
        }
        long overdue = openInvoices.stream()
                .filter(invoice -> invoice.getDueDate() != null && invoice.getDueDate().isBefore(today))
                .count();

        List<ProjectDtos.ProjectSummaryDto> projects = projectService.activeProjects().stream()
                .map(projectService::toSummary).toList();
        BigDecimal projectsBudget = projects.stream().map(ProjectDtos.ProjectSummaryDto::budgetTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal projectsCost = projects.stream().map(ProjectDtos.ProjectSummaryDto::realCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal projectsRevenue = projects.stream().map(ProjectDtos.ProjectSummaryDto::revenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CatalogDtos.ArticleDto> lowStock = stockService.levels(true).stream()
                .map(CatalogDtos.StockLevelDto::article).limit(12).toList();

        long upcomingSessions = sessionRepository.findByStartDateBetweenOrderByStartDateAsc(today,
                        today.plusDays(45)).stream()
                .filter(session -> session.getStatus() != TrainingStatus.ANNULEE)
                .filter(session -> session.getStatus() != TrainingStatus.TERMINEE)
                .count();

        return new DashboardDtos.DashboardDto(Instant.now(), periodFrom, periodTo, salesPeriod, salesMonth,
                salesPrevious, Money.round(receivables), openInvoices.size(), overdue,
                treasuryService.totalBalance(), lowStock.size(), Money.round(projectsBudget),
                Money.round(projectsCost), Money.round(projectsRevenue), projects.size(),
                productionOrderRepository.countByStatusIn(List.of(ProductionStatus.EN_PRODUCTION,
                        ProductionStatus.CONTROLE)),
                upcomingSessions,
                employeeRepository.findAllByOrderByFullNameAsc().stream()
                        .filter(employee -> employee.getStatus() == cm.renova.gestion.domain.enums.EmployeeStatus.ACTIF)
                        .count(),
                partyRepository.findByTypeOrderByNameAsc(PartyType.CLIENT).size(),
                monthlySeries(today), treasuryService.accounts(), lowStock, projects,
                productionService.queue());
    }

    /** Six derniers mois : ventes facturees et depenses de tresorerie, par mois calendaire. */
    private List<DashboardDtos.MonthlyPointDto> monthlySeries(LocalDate today) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
        List<DashboardDtos.MonthlyPointDto> points = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            LocalDate monthStart = today.minusMonths(offset).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.with(TemporalAdjusters.lastDayOfMonth());
            BigDecimal sales = Money.round(Money.nz(documentRepository.sumTotal(DocumentType.FACTURE,
                    RECOGNIZED_SALES, monthStart, monthEnd)));
            BigDecimal expenses = Money.round(Money.nz(treasuryEntryRepository.sumBetween(
                    List.of(TreasuryDirection.DEPENSE), monthStart, monthEnd)));
            points.add(new DashboardDtos.MonthlyPointDto(monthStart.format(formatter), sales, expenses));
        }
        return points;
    }

    @Transactional(readOnly = true)
    public List<TreasuryDtos.AccountDto> accounts() {
        return treasuryService.accounts();
    }

    @Transactional(readOnly = true)
    public List<TrainingSession> upcomingSessions() {
        LocalDate today = LocalDate.now();
        return sessionRepository.findByStartDateBetweenOrderByStartDateAsc(today, today.plusDays(45));
    }
}
