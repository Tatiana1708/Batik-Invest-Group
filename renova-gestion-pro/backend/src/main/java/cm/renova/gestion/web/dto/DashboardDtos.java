package cm.renova.gestion.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record MonthlyPointDto(String month, BigDecimal sales, BigDecimal expenses) {
    }

    public record DashboardDto(Instant generatedAt, LocalDate from, LocalDate to,
                               BigDecimal salesPeriod, BigDecimal salesMonth, BigDecimal salesPreviousMonth,
                               BigDecimal receivables, long unpaidInvoices, long overdueInvoices,
                               BigDecimal treasuryBalance, long lowStockCount,
                               BigDecimal projectsBudget, BigDecimal projectsCost, BigDecimal projectsRevenue,
                               long activeProjects, long productionInProgress, long upcomingSessions,
                               long activeEmployees, long clients,
                               List<MonthlyPointDto> monthlySales,
                               List<TreasuryDtos.AccountDto> accounts,
                               List<CatalogDtos.ArticleDto> lowStock,
                               List<ProjectDtos.ProjectSummaryDto> projects,
                               List<WorkshopDtos.ProductionOrderDto> productionQueue) {
    }
}
