package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.CostCategory;
import cm.renova.gestion.domain.enums.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record BudgetLineDto(Long id, String category, String label, BigDecimal plannedAmount) {
    }

    public record CostDto(Long id, String category, String label, BigDecimal amount, LocalDate costDate,
                          Long supplierId, String supplierName, String origin, String reference) {
    }

    public record ProgressDto(Long id, BigDecimal progressPercent, String note, LocalDate reportedOn,
                              String reportedBy) {
    }

    public record AssignmentDto(Long id, Long employeeId, String employeeName, String roleLabel,
                                LocalDate startDate, LocalDate endDate) {
    }

    public record ProjectDto(Long id, String code, String name, Long clientId, String clientName,
                             String location, String managerName, LocalDate startDate, LocalDate endDate,
                             String status, String description, BigDecimal progressPercent,
                             BigDecimal budgetTotal, BigDecimal realCost, BigDecimal revenue,
                             BigDecimal margin, BigDecimal marginRate, BigDecimal laborCost,
                             BigDecimal stockCost, List<BudgetLineDto> budgetLines,
                             List<CostDto> costs, List<ProgressDto> progress,
                             List<AssignmentDto> assignments) {
    }

    public record ProjectSummaryDto(Long id, String code, String name, String clientName, String status,
                                    BigDecimal progressPercent, BigDecimal budgetTotal, BigDecimal realCost,
                                    BigDecimal revenue, BigDecimal margin) {
    }

    public record CreateProjectRequest(@Size(max = 40) String code,
                                       @NotBlank @Size(max = 160) String name,
                                       Long clientId,
                                       @Size(max = 200) String location,
                                       @Size(max = 120) String managerName,
                                       LocalDate startDate,
                                       LocalDate endDate,
                                       @Size(max = 800) String description,
                                       List<@Valid BudgetLineRequest> budgetLines) {
    }

    public record UpdateProjectRequest(@NotBlank @Size(max = 160) String name,
                                       Long clientId,
                                       @Size(max = 200) String location,
                                       @Size(max = 120) String managerName,
                                       LocalDate startDate,
                                       LocalDate endDate,
                                       @NotNull ProjectStatus status,
                                       @Size(max = 800) String description) {
    }

    public record BudgetLineRequest(@NotNull CostCategory category,
                                    @NotBlank @Size(max = 160) String label,
                                    @NotNull @PositiveOrZero BigDecimal plannedAmount) {
    }

    public record CostRequest(@NotNull CostCategory category,
                              @NotBlank @Size(max = 200) String label,
                              @NotNull @Positive BigDecimal amount,
                              LocalDate costDate,
                              Long supplierId,
                              @Size(max = 120) String reference) {
    }

    public record ProgressRequest(@NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal progressPercent,
                                  @Size(max = 500) String note,
                                  LocalDate reportedOn) {
    }

    public record AssignRequest(@NotNull Long employeeId,
                                @NotBlank @Size(max = 120) String roleLabel,
                                @NotNull LocalDate startDate,
                                LocalDate endDate) {
    }
}
