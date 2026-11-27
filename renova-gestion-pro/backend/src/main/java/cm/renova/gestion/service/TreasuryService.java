package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.TreasuryAccount;
import cm.renova.gestion.domain.TreasuryEntry;
import cm.renova.gestion.domain.enums.TreasuryAccountType;
import cm.renova.gestion.domain.enums.TreasuryDirection;
import cm.renova.gestion.repository.TreasuryAccountRepository;
import cm.renova.gestion.repository.TreasuryEntryRepository;
import cm.renova.gestion.web.dto.TreasuryDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * TRE-01 a TRE-07 : solde = solde initial + recettes - depenses + transferts entrants
 * - transferts sortants. Un transfert cree deux ecritures de meme montant, sans double
 * comptage dans la consolidation.
 */
@Service
@RequiredArgsConstructor
public class TreasuryService {

    private static final List<TreasuryDirection> INCOMING =
            List.of(TreasuryDirection.RECETTE, TreasuryDirection.TRANSFERT_ENTRANT);
    private static final List<TreasuryDirection> OUTGOING =
            List.of(TreasuryDirection.DEPENSE, TreasuryDirection.TRANSFERT_SORTANT);

    private final TreasuryAccountRepository accountRepository;
    private final TreasuryEntryRepository entryRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<TreasuryDtos.AccountDto> accounts() {
        return accountRepository.findAllByOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public TreasuryAccount requireAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Compte de tresorerie introuvable : " + id));
    }

    @Transactional
    public TreasuryDtos.AccountDto createAccount(TreasuryDtos.CreateAccountRequest request) {
        TreasuryAccount account = new TreasuryAccount();
        account.setName(request.name());
        account.setType(request.type());
        account.setCurrency(request.currency() == null || request.currency().isBlank()
                ? "XAF" : request.currency().toUpperCase());
        account.setOpeningBalance(Money.round(Money.nz(request.openingBalance())));
        account.setBankReference(request.bankReference());
        accountRepository.save(account);
        auditService.log("COMPTE_TRESORERIE_CREE", "TreasuryAccount", account.getId(),
                account.getName() + " / solde initial " + account.getOpeningBalance());
        return toDto(account);
    }

    @Transactional(readOnly = true)
    public BigDecimal balance(Long accountId) {
        TreasuryAccount account = requireAccount(accountId);
        BigDecimal incoming = Money.nz(entryRepository.sumByAccountAndDirections(accountId, INCOMING));
        BigDecimal outgoing = Money.nz(entryRepository.sumByAccountAndDirections(accountId, OUTGOING));
        return Money.round(Money.nz(account.getOpeningBalance()).add(incoming).subtract(outgoing));
    }

    @Transactional(readOnly = true)
    public BigDecimal totalBalance() {
        return accountRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(account -> balance(account.getId()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public TreasuryDtos.EntryDto record(TreasuryDtos.EntryRequest request) {
        TreasuryDirection direction = parseDirection(request.direction());
        if (direction != TreasuryDirection.RECETTE && direction != TreasuryDirection.DEPENSE) {
            throw ApiException.badRequest("Utilisez l'endpoint de transfert pour un transfert entre comptes.");
        }
        TreasuryAccount account = requireAccount(request.accountId());
        TreasuryEntry entry = createEntry(account, direction, request.amount(), request.category(),
                request.label(), request.entryDate(), request.reference(), null, null, null);
        auditService.log("TRESORERIE_" + direction.name(), "TreasuryEntry", entry.getId(),
                entry.getLabel() + " / " + entry.getAmount());
        return toDto(entry);
    }

    @Transactional
    public List<TreasuryDtos.EntryDto> transfer(TreasuryDtos.TransferRequest request) {
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw ApiException.badRequest("Le compte source et le compte destination doivent differer.");
        }
        TreasuryAccount from = requireAccount(request.fromAccountId());
        TreasuryAccount to = requireAccount(request.toAccountId());
        if (Money.nz(balance(from.getId())).compareTo(Money.nz(request.amount())) < 0) {
            throw ApiException.badRequest("Solde insuffisant sur le compte " + from.getName() + ".");
        }
        String group = UUID.randomUUID().toString();
        TreasuryEntry out = createEntry(from, TreasuryDirection.TRANSFERT_SORTANT, request.amount(),
                "TRANSFERT", request.label(), request.entryDate(), null, group, null, null);
        TreasuryEntry in = createEntry(to, TreasuryDirection.TRANSFERT_ENTRANT, request.amount(),
                "TRANSFERT", request.label(), request.entryDate(), null, group, null, null);
        auditService.log("TRANSFERT_TRESORERIE", "TreasuryEntry", out.getId(),
                from.getName() + " -> " + to.getName() + " : " + request.amount());
        return List.of(toDto(out), toDto(in));
    }

    /** Ecriture generee par un reglement de facture (TRE-03) : jamais exposee telle quelle. */
    @Transactional
    public TreasuryEntry recordReceipt(TreasuryAccount account, BigDecimal amount, String category,
                                       String label, LocalDate date, String reference,
                                       String sourceType, Long sourceId) {
        return createEntry(account, TreasuryDirection.RECETTE, amount, category, label, date,
                reference, null, sourceType, sourceId);
    }

    @Transactional
    public TreasuryDtos.EntryDto reconcile(Long entryId, boolean reconciled) {
        TreasuryEntry entry = entryRepository.findById(entryId)
                .orElseThrow(() -> ApiException.notFound("Mouvement de tresorerie introuvable : " + entryId));
        entry.setReconciled(reconciled);
        entryRepository.save(entry);
        auditService.log("TRESORERIE_RAPPROCHEE", "TreasuryEntry", entryId, "Rapproche=" + reconciled);
        return toDto(entry);
    }

    @Transactional(readOnly = true)
    public List<TreasuryDtos.EntryDto> entries(Long accountId, LocalDate from, LocalDate to) {
        List<TreasuryEntry> entries;
        if (accountId != null && from != null && to != null) {
            entries = entryRepository.findByAccountIdAndEntryDateBetweenOrderByEntryDateAsc(accountId, from, to);
        } else if (accountId != null) {
            entries = entryRepository.findByAccountIdOrderByEntryDateDescIdDesc(accountId);
        } else if (from != null && to != null) {
            entries = entryRepository.findByEntryDateBetweenOrderByEntryDateAscIdAsc(from, to);
        } else {
            entries = entryRepository.findTop100ByOrderByEntryDateDescIdDesc();
        }
        return entries.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public TreasuryDtos.StatementDto statement(Long accountId, LocalDate from, LocalDate to) {
        TreasuryAccount account = requireAccount(accountId);
        BigDecimal before = Money.nz(entryRepository.sumBefore(accountId, INCOMING, from))
                .subtract(Money.nz(entryRepository.sumBefore(accountId, OUTGOING, from)));
        BigDecimal receipts = Money.nz(entryRepository.sumRange(accountId, List.of(TreasuryDirection.RECETTE), from, to));
        BigDecimal expenses = Money.nz(entryRepository.sumRange(accountId, List.of(TreasuryDirection.DEPENSE), from, to));
        BigDecimal transfersIn = Money.nz(entryRepository.sumRange(accountId,
                List.of(TreasuryDirection.TRANSFERT_ENTRANT), from, to));
        BigDecimal transfersOut = Money.nz(entryRepository.sumRange(accountId,
                List.of(TreasuryDirection.TRANSFERT_SORTANT), from, to));
        BigDecimal opening = Money.round(Money.nz(account.getOpeningBalance()).add(before));
        BigDecimal closing = Money.round(opening.add(receipts).add(transfersIn).subtract(expenses).subtract(transfersOut));
        return new TreasuryDtos.StatementDto(account.getId(), account.getName(), from, to,
                opening, Money.round(receipts), Money.round(expenses), Money.round(transfersIn),
                Money.round(transfersOut), closing,
                entryRepository.findByAccountIdAndEntryDateBetweenOrderByEntryDateAsc(accountId, from, to)
                        .stream().map(this::toDto).toList());
    }

    private TreasuryEntry createEntry(TreasuryAccount account, TreasuryDirection direction, BigDecimal amount,
                                      String category, String label, LocalDate date, String reference,
                                      String transferGroup, String sourceType, Long sourceId) {
        TreasuryEntry entry = new TreasuryEntry();
        entry.setAccount(account);
        entry.setDirection(direction);
        entry.setAmount(Money.positive(amount, "montant"));
        entry.setCategory(category);
        entry.setLabel(label);
        entry.setEntryDate(date == null ? LocalDate.now() : date);
        entry.setReference(reference);
        entry.setTransferGroup(transferGroup);
        entry.setSourceType(sourceType);
        entry.setSourceId(sourceId);
        entryRepository.save(entry);
        return entry;
    }

    private TreasuryDirection parseDirection(String raw) {
        try {
            return TreasuryDirection.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("Sens de mouvement inconnu : " + raw
                    + ". Valeurs acceptees : RECETTE, DEPENSE.");
        }
    }

    public TreasuryDtos.AccountDto toDto(TreasuryAccount account) {
        return new TreasuryDtos.AccountDto(account.getId(), account.getName(), account.getType().name(),
                account.getCurrency(), account.getOpeningBalance(), balance(account.getId()),
                account.getBankReference(), account.isActive());
    }

    public TreasuryDtos.EntryDto toDto(TreasuryEntry entry) {
        return new TreasuryDtos.EntryDto(entry.getId(), entry.getAccount().getId(),
                entry.getAccount().getName(), entry.getDirection().name(), entry.getAmount(),
                entry.getCategory(), entry.getLabel(), entry.getEntryDate(), entry.getReference(),
                entry.isReconciled(), entry.getTransferGroup(), entry.getSourceType(), entry.getSourceId(),
                entry.getCreatedBy(), entry.getCreatedAt());
    }

    /** Comptes disponibles pour un encaissement ou un paiement. */
    public TreasuryAccount requireActiveAccount(Long id) {
        TreasuryAccount account = requireAccount(id);
        if (!account.isActive()) {
            throw ApiException.badRequest("Le compte " + account.getName() + " est desactive.");
        }
        return account;
    }

    public String defaultCategory(TreasuryAccountType type) {
        return switch (type) {
            case CAISSE -> "CAISSE";
            case BANQUE -> "BANQUE";
            case MOBILE_MONEY -> "MOBILE_MONEY";
        };
    }
}
