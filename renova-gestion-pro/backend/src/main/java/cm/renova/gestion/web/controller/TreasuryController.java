package cm.renova.gestion.web.controller;

import cm.renova.gestion.service.TreasuryService;
import cm.renova.gestion.web.dto.TreasuryDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/treasury")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DIRECTION','COMPTABLE','COMMERCIAL','CHEF_CHANTIER')")
public class TreasuryController {

    private final TreasuryService treasuryService;

    @GetMapping("/accounts")
    public List<TreasuryDtos.AccountDto> accounts() {
        return treasuryService.accounts();
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE')")
    public TreasuryDtos.AccountDto createAccount(@Valid @RequestBody TreasuryDtos.CreateAccountRequest request) {
        return treasuryService.createAccount(request);
    }

    @GetMapping("/entries")
    public List<TreasuryDtos.EntryDto> entries(
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return treasuryService.entries(accountId, from, to);
    }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE')")
    public TreasuryDtos.EntryDto record(@Valid @RequestBody TreasuryDtos.EntryRequest request) {
        return treasuryService.record(request);
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE')")
    public List<TreasuryDtos.EntryDto> transfer(@Valid @RequestBody TreasuryDtos.TransferRequest request) {
        return treasuryService.transfer(request);
    }

    @GetMapping("/accounts/{accountId}/statement")
    public TreasuryDtos.StatementDto statement(
            @PathVariable Long accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return treasuryService.statement(accountId, from, to);
    }

    @PatchMapping("/entries/{id}/reconcile")
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE')")
    public TreasuryDtos.EntryDto reconcile(@PathVariable Long id, @RequestParam boolean reconciled) {
        return treasuryService.reconcile(id, reconciled);
    }
}
