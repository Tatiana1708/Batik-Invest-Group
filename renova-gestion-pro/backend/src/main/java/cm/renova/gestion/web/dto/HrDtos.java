package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.EmployeeStatus;
import cm.renova.gestion.domain.enums.PayslipStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class HrDtos {

    private HrDtos() {
    }

    public record EmployeeDto(Long id, String code, String fullName, String position, String phone,
                              String email, LocalDate hireDate, BigDecimal contractSalary, String status,
                              String notes) {
    }

    public record SaveEmployeeRequest(@Size(max = 40) String code,
                                      @NotBlank @Size(max = 160) String fullName,
                                      @NotBlank @Size(max = 120) String position,
                                      @Size(max = 40) String phone,
                                      @Email @Size(max = 140) String email,
                                      LocalDate hireDate,
                                      @PositiveOrZero BigDecimal contractSalary,
                                      EmployeeStatus status,
                                      @Size(max = 500) String notes) {
    }

    public record AdvanceDto(Long id, Long employeeId, String employeeName, LocalDate advanceDate,
                             BigDecimal amount, String reason, boolean settled) {
    }

    public record AdvanceRequest(@NotNull Long employeeId,
                                 @NotNull @Positive BigDecimal amount,
                                 LocalDate advanceDate,
                                 @Size(max = 300) String reason) {
    }

    public record PayslipDto(Long id, Long employeeId, String employeeName, int periodYear, int periodMonth,
                             BigDecimal grossSalary, BigDecimal advances, BigDecimal otherDeductions,
                             BigDecimal netPayable, String status, Instant generatedAt, String note) {
    }

    public record GeneratePayslipRequest(@NotNull Long employeeId,
                                         @NotNull @Min(2000) @Max(2100) Integer periodYear,
                                         @NotNull @Min(1) @Max(12) Integer periodMonth,
                                         @PositiveOrZero BigDecimal grossSalary,
                                         @PositiveOrZero BigDecimal otherDeductions,
                                         @Size(max = 500) String note) {
    }

    public record PayslipStatusRequest(@NotNull PayslipStatus status) {
    }

    public record AssignmentRequestDto(Long id, Long employeeId, String employeeName, String roleLabel,
                                       LocalDate startDate, LocalDate endDate) {
    }
}
