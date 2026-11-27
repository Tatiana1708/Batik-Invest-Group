package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.EmployeeStatus;
import cm.renova.gestion.service.HrService;
import cm.renova.gestion.web.dto.HrDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hr")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DIRECTION','RH')")
public class HrController {

    private final HrService hrService;

    @GetMapping("/employees")
    public List<HrDtos.EmployeeDto> employees(@RequestParam(required = false) String search,
                                              @RequestParam(required = false) EmployeeStatus status) {
        return hrService.employees(search, status);
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public HrDtos.EmployeeDto createEmployee(@Valid @RequestBody HrDtos.SaveEmployeeRequest request) {
        return hrService.createEmployee(request);
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public HrDtos.EmployeeDto updateEmployee(@PathVariable Long id,
                                             @Valid @RequestBody HrDtos.SaveEmployeeRequest request) {
        return hrService.updateEmployee(id, request);
    }

    @GetMapping("/advances")
    public List<HrDtos.AdvanceDto> advances(@RequestParam(required = false) Long employeeId) {
        return hrService.advances(employeeId);
    }

    @PostMapping("/advances")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public HrDtos.AdvanceDto createAdvance(@Valid @RequestBody HrDtos.AdvanceRequest request) {
        return hrService.createAdvance(request);
    }

    @GetMapping("/payslips")
    public List<HrDtos.PayslipDto> payslips(@RequestParam(required = false) Integer year,
                                            @RequestParam(required = false) Integer month) {
        return hrService.payslips(year, month);
    }

    @GetMapping("/employees/{id}/payslips")
    public List<HrDtos.PayslipDto> employeePayslips(@PathVariable Long id) {
        return hrService.employeePayslips(id);
    }

    /** RH-04 : brut, avances de la periode et retenues saisies, aucune formule fiscale inventee. */
    @PostMapping("/payslips")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public HrDtos.PayslipDto generate(@Valid @RequestBody HrDtos.GeneratePayslipRequest request) {
        return hrService.generatePayslip(request);
    }

    @PostMapping("/payslips/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public HrDtos.PayslipDto payslipStatus(@PathVariable Long id,
                                           @Valid @RequestBody HrDtos.PayslipStatusRequest request) {
        return hrService.changePayslipStatus(id, request.status());
    }
}
