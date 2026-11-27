package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.Employee;
import cm.renova.gestion.domain.Payslip;
import cm.renova.gestion.domain.SalaryAdvance;
import cm.renova.gestion.domain.enums.EmployeeStatus;
import cm.renova.gestion.domain.enums.PayslipStatus;
import cm.renova.gestion.repository.EmployeeRepository;
import cm.renova.gestion.repository.PayslipRepository;
import cm.renova.gestion.repository.SalaryAdvanceRepository;
import cm.renova.gestion.web.dto.HrDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * RH-01 a RH-06. Le bulletin reprend le salaire contractuel (ou un brut saisi), deduit les
 * avances non reglees de la periode et les autres retenues saisies. Aucune formule fiscale
 * ou sociale n'est inventee : RH-05 reste a valider par un specialiste.
 */
@Service
@RequiredArgsConstructor
public class HrService {

    private final EmployeeRepository employeeRepository;
    private final SalaryAdvanceRepository advanceRepository;
    private final PayslipRepository payslipRepository;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<HrDtos.EmployeeDto> employees(String search, EmployeeStatus status) {
        List<Employee> employees;
        if (search != null && !search.isBlank()) {
            employees = employeeRepository.findByFullNameContainingIgnoreCaseOrderByFullNameAsc(search);
        } else if (status != null) {
            employees = employeeRepository.findByStatus(status);
        } else {
            employees = employeeRepository.findAllByOrderByFullNameAsc();
        }
        return employees.stream().map(this::toDto).toList();
    }

    @Transactional
    public HrDtos.EmployeeDto createEmployee(HrDtos.SaveEmployeeRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? numberingService.nextReference("EMP", LocalDate.now().getYear(),
                        candidate -> employeeRepository.existsByCodeIgnoreCase(candidate))
                : request.code().trim();
        if (employeeRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Le matricule " + code + " existe deja.");
        }
        Employee employee = new Employee();
        employee.setCode(code);
        apply(employee, request);
        employeeRepository.save(employee);
        auditService.log("EMPLOYE_CREE", "Employee", employee.getId(), employee.getCode());
        return toDto(employee);
    }

    @Transactional
    public HrDtos.EmployeeDto updateEmployee(Long id, HrDtos.SaveEmployeeRequest request) {
        Employee employee = requireEmployee(id);
        apply(employee, request);
        employeeRepository.save(employee);
        auditService.log("EMPLOYE_MODIFIE", "Employee", employee.getId(), employee.getCode());
        return toDto(employee);
    }

    @Transactional(readOnly = true)
    public List<HrDtos.AdvanceDto> advances(Long employeeId) {
        List<SalaryAdvance> advances = employeeId == null
                ? advanceRepository.findBySettledFalseOrderByAdvanceDateAsc()
                : advanceRepository.findByEmployeeIdOrderByAdvanceDateDescIdDesc(employeeId);
        return advances.stream().map(this::toDto).toList();
    }

    @Transactional
    public HrDtos.AdvanceDto createAdvance(HrDtos.AdvanceRequest request) {
        Employee employee = requireEmployee(request.employeeId());
        SalaryAdvance advance = new SalaryAdvance();
        advance.setEmployee(employee);
        advance.setAmount(Money.positive(request.amount(), "montant"));
        advance.setAdvanceDate(request.advanceDate() == null ? LocalDate.now() : request.advanceDate());
        advance.setReason(request.reason());
        advanceRepository.save(advance);
        auditService.log("AVANCE_SALAIRE", "SalaryAdvance", advance.getId(),
                employee.getFullName() + " / " + advance.getAmount());
        return toDto(advance);
    }

    @Transactional(readOnly = true)
    public List<HrDtos.PayslipDto> payslips(Integer year, Integer month) {
        List<Payslip> payslips = (year == null || month == null)
                ? payslipRepository.findAll()
                : payslipRepository.findByPeriodYearAndPeriodMonthOrderByEmployeeFullNameAsc(year, month);
        return payslips.stream().map(this::toDto).toList();
    }

    /** RH-04 : generation idempotente par employe et periode. */
    @Transactional
    public HrDtos.PayslipDto generatePayslip(HrDtos.GeneratePayslipRequest request) {
        Employee employee = requireEmployee(request.employeeId());
        if (payslipRepository.findByEmployeeIdAndPeriodYearAndPeriodMonth(employee.getId(),
                request.periodYear(), request.periodMonth()).isPresent()) {
            throw ApiException.conflict("Un bulletin existe deja pour " + employee.getFullName()
                    + " sur " + request.periodMonth() + "/" + request.periodYear() + ".");
        }
        LocalDate from = LocalDate.of(request.periodYear(), request.periodMonth(), 1);
        LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
        BigDecimal gross = Money.round(request.grossSalary() == null
                ? Money.nz(employee.getContractSalary()) : request.grossSalary());
        BigDecimal advances = Money.round(Money.nz(advanceRepository.unsettledTotal(employee.getId(), from, to)));
        BigDecimal other = Money.round(Money.nz(request.otherDeductions()));
        BigDecimal net = Money.round(gross.subtract(advances).subtract(other));
        if (net.signum() < 0) {
            throw ApiException.badRequest("Le net a payer est negatif : verifiez les avances et retenues.");
        }
        Payslip payslip = new Payslip();
        payslip.setEmployee(employee);
        payslip.setPeriodYear(request.periodYear());
        payslip.setPeriodMonth(request.periodMonth());
        payslip.setGrossSalary(gross);
        payslip.setAdvances(advances);
        payslip.setOtherDeductions(other);
        payslip.setNetPayable(net);
        payslip.setStatus(PayslipStatus.BROUILLON);
        payslip.setGeneratedAt(Instant.now());
        payslip.setNote(request.note());
        payslipRepository.save(payslip);
        auditService.log("BULLETIN_GENERE", "Payslip", payslip.getId(),
                employee.getFullName() + " " + request.periodMonth() + "/" + request.periodYear()
                        + " net " + net);
        return toDto(payslip);
    }

    @Transactional
    public HrDtos.PayslipDto changePayslipStatus(Long id, PayslipStatus status) {
        Payslip payslip = payslipRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Bulletin introuvable : " + id));
        if (status == PayslipStatus.PAYE && payslip.getStatus() == PayslipStatus.BROUILLON) {
            throw ApiException.conflict("Le bulletin doit etre valide avant d'etre marque paye.");
        }
        payslip.setStatus(status);
        if (status == PayslipStatus.VALIDE) {
            LocalDate from = LocalDate.of(payslip.getPeriodYear(), payslip.getPeriodMonth(), 1);
            LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
            advanceRepository.findByEmployeeIdAndAdvanceDateBetweenAndSettledFalse(
                            payslip.getEmployee().getId(), from, to)
                    .forEach(advance -> {
                        advance.setSettled(true);
                        advanceRepository.save(advance);
                    });
        }
        payslipRepository.save(payslip);
        auditService.log("BULLETIN_STATUT", "Payslip", payslip.getId(), status.name());
        return toDto(payslip);
    }

    @Transactional(readOnly = true)
    public List<HrDtos.PayslipDto> employeePayslips(Long employeeId) {
        return payslipRepository.findByEmployeeIdOrderByPeriodYearDescPeriodMonthDesc(employeeId).stream()
                .map(this::toDto).toList();
    }

    private Employee requireEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Employe introuvable : " + id));
    }

    private void apply(Employee employee, HrDtos.SaveEmployeeRequest request) {
        employee.setFullName(request.fullName());
        employee.setPosition(request.position());
        employee.setPhone(request.phone());
        employee.setEmail(request.email());
        employee.setHireDate(request.hireDate());
        employee.setContractSalary(Money.round(Money.nz(request.contractSalary())));
        if (request.status() != null) {
            employee.setStatus(request.status());
        }
        employee.setNotes(request.notes());
    }

    public HrDtos.EmployeeDto toDto(Employee employee) {
        return new HrDtos.EmployeeDto(employee.getId(), employee.getCode(), employee.getFullName(),
                employee.getPosition(), employee.getPhone(), employee.getEmail(), employee.getHireDate(),
                employee.getContractSalary(), employee.getStatus().name(), employee.getNotes());
    }

    public HrDtos.AdvanceDto toDto(SalaryAdvance advance) {
        return new HrDtos.AdvanceDto(advance.getId(), advance.getEmployee().getId(),
                advance.getEmployee().getFullName(), advance.getAdvanceDate(), advance.getAmount(),
                advance.getReason(), advance.isSettled());
    }

    public HrDtos.PayslipDto toDto(Payslip payslip) {
        return new HrDtos.PayslipDto(payslip.getId(), payslip.getEmployee().getId(),
                payslip.getEmployee().getFullName(), payslip.getPeriodYear(), payslip.getPeriodMonth(),
                payslip.getGrossSalary(), payslip.getAdvances(), payslip.getOtherDeductions(),
                payslip.getNetPayable(), payslip.getStatus().name(), payslip.getGeneratedAt(),
                payslip.getNote());
    }

    @Transactional(readOnly = true)
    public long activeEmployees() {
        return employeeRepository.findByStatus(EmployeeStatus.ACTIF).size();
    }
}
