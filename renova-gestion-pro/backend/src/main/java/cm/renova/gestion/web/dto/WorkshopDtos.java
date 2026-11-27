package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.InterventionStatus;
import cm.renova.gestion.domain.enums.InterventionType;
import cm.renova.gestion.domain.enums.MachineType;
import cm.renova.gestion.domain.enums.ProductionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class WorkshopDtos {

    private WorkshopDtos() {
    }

    public record ConsumptionDto(Long id, Long articleId, String articleCode, String articleName,
                                 BigDecimal quantity, BigDecimal unitCost, BigDecimal totalCost) {
    }

    public record InterventionDto(Long id, String code, String type, Long projectId, String projectCode,
                                  Long clientId, String clientName, String description, BigDecimal area,
                                  BigDecimal quantity, String unit, BigDecimal laborCost,
                                  BigDecimal billedAmount, BigDecimal materialCost, BigDecimal totalCost,
                                  String team, String status, LocalDate plannedDate, LocalDate completedDate,
                                  String note, List<ConsumptionDto> consumptions) {
    }

    public record CreateInterventionRequest(@NotNull InterventionType type,
                                            Long projectId,
                                            Long clientId,
                                            @NotBlank @Size(max = 240) String description,
                                            @PositiveOrZero BigDecimal area,
                                            @PositiveOrZero BigDecimal quantity,
                                            @Size(max = 20) String unit,
                                            @PositiveOrZero BigDecimal laborCost,
                                            @PositiveOrZero BigDecimal billedAmount,
                                            @Size(max = 120) String team,
                                            LocalDate plannedDate,
                                            @Size(max = 500) String note) {
    }

    public record ConsumptionRequest(@NotNull Long articleId,
                                     @NotNull @Positive BigDecimal quantity,
                                     @PositiveOrZero BigDecimal unitCost) {
    }

    public record InterventionStatusRequest(@NotNull InterventionStatus status,
                                            @Size(max = 500) String note) {
    }

    public record ProductionOrderDto(Long id, String reference, Long clientId, String clientName,
                                     Long projectId, String projectCode, String description, String material,
                                     BigDecimal quantity, String fileName, String machine, int priority,
                                     String status, String operatorName, LocalDate targetDate,
                                     BigDecimal machineMinutes, Instant startedAt, Instant finishedAt,
                                     String note) {
    }

    public record CreateProductionOrderRequest(Long clientId,
                                               Long projectId,
                                               @NotBlank @Size(max = 240) String description,
                                               @Size(max = 120) String material,
                                               @PositiveOrZero BigDecimal quantity,
                                               @Size(max = 120) String fileName,
                                               @NotNull MachineType machine,
                                               @PositiveOrZero Integer priority,
                                               LocalDate targetDate,
                                               @Size(max = 600) String note) {
    }

    public record ProductionStatusRequest(@NotNull ProductionStatus status,
                                          @Size(max = 120) String operatorName,
                                          @PositiveOrZero BigDecimal machineMinutes,
                                          @Size(max = 600) String note) {
    }
}
