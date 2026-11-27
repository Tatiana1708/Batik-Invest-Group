package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.Party;
import cm.renova.gestion.domain.enums.DocumentStatus;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.repository.CommercialDocumentRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.PaymentRepository;
import cm.renova.gestion.web.dto.CatalogDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** TIE-01 a TIE-04 : fiche tiers partagee, detection de doublons, encours et historique. */
@Service
@RequiredArgsConstructor
public class PartyService {

    private static final List<DocumentStatus> OPEN_INVOICE =
            List.of(DocumentStatus.ISSUED, DocumentStatus.PARTIALLY_PAID);

    private final PartyRepository repository;
    private final CommercialDocumentRepository documentRepository;
    private final PaymentRepository paymentRepository;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<CatalogDtos.PartyDto> list(PartyType type, String search) {
        List<Party> parties;
        if (search != null && !search.isBlank()) {
            parties = repository.findByTypeAndNameContainingIgnoreCaseOrderByNameAsc(
                    type == null ? PartyType.CLIENT : type, search);
            if (type == null) {
                parties = repository.findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(search, search);
            }
        } else if (type != null) {
            parties = repository.findByTypeOrderByNameAsc(type);
        } else {
            parties = repository.findAllByOrderByNameAsc();
        }
        return parties.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.PartyDto get(Long id) {
        return toDto(requireParty(id));
    }

    @Transactional(readOnly = true)
    public Party requireParty(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Tiers introuvable : " + id));
    }

    @Transactional
    public CatalogDtos.PartyDto create(CatalogDtos.SavePartyRequest request) {
        if (request.phone() != null && !request.phone().isBlank()
                && repository.existsByNameIgnoreCaseAndPhone(request.name().trim(), request.phone().trim())) {
            throw ApiException.conflict("TIE-01 : un tiers porte deja ce nom avec ce telephone.");
        }
        String code = request.code() == null || request.code().isBlank()
                ? numberingService.nextReference(request.type() == PartyType.CLIENT ? "CLI" : "FOU",
                LocalDate.now().getYear(), candidate -> repository.existsByCodeIgnoreCase(candidate))
                : request.code().trim();
        if (repository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Le code tiers " + code + " existe deja.");
        }
        Party party = new Party();
        party.setCode(code);
        apply(party, request);
        repository.save(party);
        auditService.log("TIERS_CREE", "Party", party.getId(), party.getType() + " / " + party.getName());
        return toDto(party);
    }

    @Transactional
    public CatalogDtos.PartyDto update(Long id, CatalogDtos.SavePartyRequest request) {
        Party party = requireParty(id);
        if (request.code() != null && !request.code().isBlank()
                && !request.code().equalsIgnoreCase(party.getCode())) {
            if (repository.existsByCodeIgnoreCase(request.code())) {
                throw ApiException.conflict("Le code tiers " + request.code() + " existe deja.");
            }
            party.setCode(request.code().trim());
        }
        apply(party, request);
        repository.save(party);
        auditService.log("TIERS_MODIFIE", "Party", party.getId(), party.getName());
        return toDto(party);
    }

    @Transactional(readOnly = true)
    public CatalogDtos.PartyHistoryDto history(Long id) {
        Party party = requireParty(id);
        List<CommercialDocument> documents = documentRepository.findByPartyIdOrderByIssueDateDescIdDesc(id)
                .stream().filter(document -> document.getStatus() != DocumentStatus.CANCELLED).toList();
        List<CatalogDtos.PartyDocumentDto> items = documents.stream().map(document -> {
            BigDecimal paid = Money.round(Money.nz(paymentRepository.sumByInvoice(document.getId())));
            BigDecimal balance = document.getType() == DocumentType.FACTURE
                    ? Money.round(Money.nz(document.getTotal()).subtract(paid)) : BigDecimal.ZERO;
            return new CatalogDtos.PartyDocumentDto(document.getId(), document.getType().name(),
                    document.getNumber(), document.getIssueDate(), document.getStatus().name(),
                    document.getTotal(), paid, balance);
        }).toList();
        BigDecimal outstanding = items.stream()
                .filter(item -> "FACTURE".equals(item.type()))
                .map(CatalogDtos.PartyDocumentDto::balance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CatalogDtos.PartyHistoryDto(toDto(party), items, Money.round(outstanding));
    }

    /** TIE-04 : liste des encours clients, utilisable pour les relances. */
    @Transactional(readOnly = true)
    public List<CatalogDtos.PartyDto> receivables() {
        return repository.findByTypeOrderByNameAsc(PartyType.CLIENT).stream()
                .filter(party -> outstanding(party.getId()).signum() > 0)
                .map(this::toDto)
                .toList();
    }

    public BigDecimal outstanding(Long partyId) {
        List<CommercialDocument> invoices = documentRepository.findByTypeAndStatusIn(DocumentType.FACTURE,
                OPEN_INVOICE);
        return invoices.stream()
                .filter(invoice -> invoice.getParty() != null && invoice.getParty().getId().equals(partyId))
                .map(invoice -> Money.nz(invoice.getTotal())
                        .subtract(Money.nz(paymentRepository.sumByInvoice(invoice.getId()))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void apply(Party party, CatalogDtos.SavePartyRequest request) {
        party.setType(request.type());
        party.setName(request.name());
        party.setPhone(request.phone());
        party.setEmail(request.email());
        party.setAddress(request.address());
        party.setTaxId(request.taxId());
        party.setCreditLimit(Money.round(Money.nz(request.creditLimit())));
        party.setNotes(request.notes());
        if (request.active() != null) {
            party.setActive(request.active());
        }
    }

    public CatalogDtos.PartyDto toDto(Party party) {
        BigDecimal outstanding = party.getType() == PartyType.CLIENT ? outstanding(party.getId())
                : BigDecimal.ZERO;
        BigDecimal revenue = Money.round(Money.nz(documentRepository.sumByParty(party.getId(),
                DocumentType.FACTURE, List.of(DocumentStatus.ISSUED, DocumentStatus.PARTIALLY_PAID,
                        DocumentStatus.PAID))));
        return new CatalogDtos.PartyDto(party.getId(), party.getCode(), party.getType().name(),
                party.getName(), party.getPhone(), party.getEmail(), party.getAddress(),
                party.getTaxId(), party.getCreditLimit(), party.isActive(), party.getNotes(),
                Money.round(outstanding), revenue);
    }
}
