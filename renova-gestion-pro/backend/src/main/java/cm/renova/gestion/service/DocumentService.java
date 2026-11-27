package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.Article;
import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.DocumentLine;
import cm.renova.gestion.domain.Party;
import cm.renova.gestion.domain.Payment;
import cm.renova.gestion.domain.Project;
import cm.renova.gestion.domain.TreasuryAccount;
import cm.renova.gestion.domain.TreasuryEntry;
import cm.renova.gestion.domain.enums.DocumentStatus;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.domain.enums.StockMovementType;
import cm.renova.gestion.repository.ArticleRepository;
import cm.renova.gestion.repository.CommercialDocumentRepository;
import cm.renova.gestion.repository.PartyRepository;
import cm.renova.gestion.repository.PaymentRepository;
import cm.renova.gestion.repository.ProjectRepository;
import cm.renova.gestion.web.dto.DocumentDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-01 a DOC-07 :
 * - un brouillon est libre tant qu'il n'est pas emis ;
 * - un document emis n'est jamais efface : l'annulation conserve la trace et contre-passe ;
 * - un document ne genere qu'un seul effet de stock ou de tresorerie.
 */
@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final List<DocumentStatus> QUOTE_OPEN =
            List.of(DocumentStatus.SENT, DocumentStatus.ACCEPTED);
    private static final List<DocumentStatus> ORDER_OPEN =
            List.of(DocumentStatus.SENT, DocumentStatus.PARTIALLY_RECEIVED, DocumentStatus.RECEIVED);

    private final CommercialDocumentRepository documentRepository;
    private final PaymentRepository paymentRepository;
    private final PartyRepository partyRepository;
    private final ArticleRepository articleRepository;
    private final ProjectRepository projectRepository;
    private final StockService stockService;
    private final TreasuryService treasuryService;
    private final NumberingService numberingService;
    private final SettingsService settingsService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<DocumentDtos.DocumentDto> list(DocumentType type, String status) {
        List<CommercialDocument> documents = type == null
                ? documentRepository.findAllByOrderByIssueDateDescIdDesc()
                : documentRepository.findByTypeOrderByIssueDateDescIdDesc(type);
        return documents.stream()
                .filter(document -> status == null || status.isBlank()
                        || document.getStatus().name().equalsIgnoreCase(status))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.DocumentDto> byParty(Long partyId) {
        return documentRepository.findByPartyIdOrderByIssueDateDescIdDesc(partyId).stream()
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.DocumentDto> byProject(Long projectId) {
        return documentRepository.findAllByOrderByIssueDateDescIdDesc().stream()
                .filter(document -> document.getProject() != null
                        && document.getProject().getId().equals(projectId))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public DocumentDtos.DocumentDto get(Long id) {
        return toDto(requireDocument(id));
    }

    @Transactional(readOnly = true)
    public CommercialDocument requireDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Document introuvable : " + id));
    }

    @Transactional
    public DocumentDtos.DocumentDto create(DocumentDtos.CreateDocumentRequest request) {
        if (request.type() == DocumentType.RECU) {
            throw ApiException.badRequest("Un recu est genere automatiquement par un reglement.");
        }
        CommercialDocument document = new CommercialDocument();
        document.setType(request.type());
        document.setStatus(DocumentStatus.DRAFT);
        applyHeader(document, request);
        document.setStockImpact(request.type() == DocumentType.FACTURE
                && Boolean.TRUE.equals(request.stockImpact() == null ? Boolean.TRUE : request.stockImpact()));
        replaceLines(document, request.lines());
        documentRepository.save(document);
        auditService.log("DOCUMENT_BROUILLON_CREE", "CommercialDocument", document.getId(),
                document.getType() + " / " + describeParty(document));
        return toDto(document);
    }

    @Transactional
    public DocumentDtos.DocumentDto update(Long id, DocumentDtos.CreateDocumentRequest request) {
        CommercialDocument document = requireDocument(id);
        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw ApiException.conflict("Seul un brouillon est modifiable (statut actuel : "
                    + document.getStatus() + ").");
        }
        if (request.type() != document.getType()) {
            throw ApiException.badRequest("Le type d'un document existant ne peut pas etre change.");
        }
        applyHeader(document, request);
        if (request.stockImpact() != null) {
            document.setStockImpact(request.type() == DocumentType.FACTURE && request.stockImpact());
        }
        replaceLines(document, request.lines());
        documentRepository.save(document);
        auditService.log("DOCUMENT_BROUILLON_MODIFIE", "CommercialDocument", document.getId(),
                document.getType() + " / " + describeParty(document));
        return toDto(document);
    }

    @Transactional
    public void deleteDraft(Long id) {
        CommercialDocument document = requireDocument(id);
        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw ApiException.conflict("Un document emis ne peut pas etre supprime : utilisez l'annulation.");
        }
        if (!documentRepository.findBySourceDocumentId(id).isEmpty()) {
            throw ApiException.conflict("Ce document est la source d'un autre document.");
        }
        documentRepository.delete(document);
        auditService.log("DOCUMENT_BROUILLON_SUPPRIME", "CommercialDocument", id, describeParty(document));
    }

    /** Emission : numerotation attribuee ici, effet de stock unique pour une facture. */
    @Transactional
    public DocumentDtos.DocumentDto send(Long id) {
        CommercialDocument document = requireDocument(id);
        if (document.getStatus() != DocumentStatus.DRAFT) {
            throw ApiException.conflict("Seul un brouillon peut etre emis.");
        }
        if (document.getLines().isEmpty()) {
            throw ApiException.badRequest("Un document sans ligne ne peut pas etre emis.");
        }
        document.setNumber(numberingService.nextDocumentNumber(document.getType(),
                document.getIssueDate().getYear()));
        document.setStatus(document.getType() == DocumentType.FACTURE
                ? DocumentStatus.ISSUED : DocumentStatus.SENT);
        if (document.getType() == DocumentType.FACTURE) {
            applyStock(document);
        }
        documentRepository.save(document);
        auditService.log("DOCUMENT_EMIS", "CommercialDocument", document.getId(), document.getNumber());
        return toDto(document);
    }

    @Transactional
    public DocumentDtos.DocumentDto accept(Long id) {
        CommercialDocument document = requireStatus(id, DocumentType.DEVIS, DocumentStatus.SENT);
        document.setStatus(DocumentStatus.ACCEPTED);
        documentRepository.save(document);
        auditService.log("DEVIS_ACCEPTE", "CommercialDocument", document.getId(), document.getNumber());
        return toDto(document);
    }

    @Transactional
    public DocumentDtos.DocumentDto refuse(Long id) {
        CommercialDocument document = requireDocument(id);
        if (document.getType() != DocumentType.DEVIS || !QUOTE_OPEN.contains(document.getStatus())) {
            throw ApiException.conflict("Seul un devis envoye ou accepte peut etre refuse.");
        }
        document.setStatus(DocumentStatus.REFUSED);
        documentRepository.save(document);
        auditService.log("DEVIS_REFUSE", "CommercialDocument", document.getId(), document.getNumber());
        return toDto(document);
    }

    @Transactional
    public DocumentDtos.DocumentDto expire(Long id) {
        CommercialDocument document = requireStatus(id, DocumentType.DEVIS, DocumentStatus.SENT);
        document.setStatus(DocumentStatus.EXPIRED);
        documentRepository.save(document);
        auditService.log("DEVIS_EXPIRE", "CommercialDocument", document.getId(), document.getNumber());
        return toDto(document);
    }

    /** DOC-03 : conversion unique d'un devis accepte en facture. */
    @Transactional
    public DocumentDtos.DocumentDto convert(Long id) {
        CommercialDocument quote = requireStatus(id, DocumentType.DEVIS, DocumentStatus.ACCEPTED);
        if (documentRepository.existsBySourceDocumentIdAndType(quote.getId(), DocumentType.FACTURE)) {
            throw ApiException.conflict("Ce devis a deja ete converti en facture.");
        }
        CommercialDocument invoice = new CommercialDocument();
        invoice.setType(DocumentType.FACTURE);
        invoice.setStatus(DocumentStatus.ISSUED);
        invoice.setParty(quote.getParty());
        invoice.setProject(quote.getProject());
        invoice.setIssueDate(LocalDate.now());
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setNotes(quote.getNotes());
        invoice.setExternalReference(quote.getNumber());
        invoice.setSourceDocument(quote);
        invoice.setStockImpact(true);
        invoice.setGlobalDiscountRate(quote.getGlobalDiscountRate());
        for (DocumentLine line : quote.getLines()) {
            DocumentLine copy = new DocumentLine();
            copy.setArticle(line.getArticle());
            copy.setDesignation(line.getDesignation());
            copy.setQuantity(line.getQuantity());
            copy.setUnitPrice(line.getUnitPrice());
            copy.setDiscountRate(line.getDiscountRate());
            copy.setVatRate(line.getVatRate());
            invoice.addLine(copy);
        }
        recalculate(invoice);
        invoice.setNumber(numberingService.nextDocumentNumber(DocumentType.FACTURE,
                invoice.getIssueDate().getYear()));
        applyStock(invoice);
        documentRepository.save(invoice);
        quote.setStatus(DocumentStatus.CONVERTED);
        documentRepository.save(quote);
        auditService.log("DEVIS_CONVERTI", "CommercialDocument", quote.getId(),
                quote.getNumber() + " -> " + invoice.getNumber());
        return toDto(invoice);
    }

    /** DOC-07 / REC-04 : annulation tracee avec contre-passation, jamais de suppression. */
    @Transactional
    public DocumentDtos.DocumentDto cancel(Long id, String reason) {
        CommercialDocument document = requireDocument(id);
        if (document.getStatus() == DocumentStatus.CANCELLED) {
            throw ApiException.conflict("Ce document est deja annule.");
        }
        if (document.getType() == DocumentType.FACTURE
                && !paymentRepository.findByInvoiceIdOrderByPaidAtDescIdDesc(id).isEmpty()) {
            throw ApiException.conflict("Une facture deja reglee ne peut pas etre annulee : emettez un avoir."
                    + " (regle a valider avec le responsable comptable)");
        }
        if (document.getType() == DocumentType.BON_COMMANDE
                && document.getStatus() != DocumentStatus.DRAFT) {
            reverseReception(document);
        }
        if (document.isStockApplied()) {
            reverseStock(document);
        }
        document.setStatus(DocumentStatus.CANCELLED);
        document.setCancelReason(reason);
        documentRepository.save(document);
        auditService.log("DOCUMENT_ANNULE", "CommercialDocument", document.getId(),
                (document.getNumber() == null ? "(brouillon)" : document.getNumber()) + " : " + reason);
        return toDto(document);
    }

    /** DOC-04/05, TRE-03 : encaissement, recu et mouvement de tresorerie en une operation. */
    @Transactional
    public DocumentDtos.PaymentDto pay(Long id, DocumentDtos.PayRequest request) {
        CommercialDocument invoice = requireDocument(id);
        if (invoice.getType() != DocumentType.FACTURE) {
            throw ApiException.conflict("Seule une facture peut recevoir un reglement.");
        }
        if (invoice.getStatus() != DocumentStatus.ISSUED
                && invoice.getStatus() != DocumentStatus.PARTIALLY_PAID) {
            throw ApiException.conflict("La facture doit etre emise pour etre reglee (statut actuel : "
                    + invoice.getStatus() + ").");
        }
        BigDecimal balance = balanceDue(invoice);
        BigDecimal amount = Money.round(Money.nz(request.amount()));
        if (amount.compareTo(balance) > 0) {
            throw ApiException.badRequest("Le montant depasse le solde du : " + balance
                    + ". Un avoir ou une avance doit etre traite separement (TRE-03).");
        }
        TreasuryAccount account = treasuryService.requireActiveAccount(request.accountId());
        LocalDate paidAt = request.paidAt() == null ? LocalDate.now() : request.paidAt();

        CommercialDocument receipt = new CommercialDocument();
        receipt.setType(DocumentType.RECU);
        receipt.setStatus(DocumentStatus.ISSUED);
        receipt.setParty(invoice.getParty());
        receipt.setIssueDate(paidAt);
        receipt.setTotal(amount);
        receipt.setSubtotal(amount);
        receipt.setSourceDocument(invoice);
        receipt.setNotes("Reglement de la facture " + invoice.getNumber());
        receipt.setNumber(numberingService.nextDocumentNumber(DocumentType.RECU, paidAt.getYear()));
        documentRepository.save(receipt);

        TreasuryEntry entry = treasuryService.recordReceipt(account, amount, "VENTE",
                "Reglement facture " + invoice.getNumber() + " - " + describeParty(invoice),
                paidAt, receipt.getNumber(), "FACTURE", invoice.getId());

        Payment payment = new Payment();
        payment.setNumber("REG-" + receipt.getNumber().substring(4));
        payment.setInvoice(invoice);
        payment.setAmount(amount);
        payment.setMethod(request.method());
        payment.setReference(request.reference());
        payment.setPaidAt(paidAt);
        payment.setReceipt(receipt);
        payment.setTreasuryEntry(entry);
        paymentRepository.save(payment);

        BigDecimal paid = paidAmount(invoice);
        invoice.setStatus(paid.compareTo(Money.nz(invoice.getTotal())) >= 0
                ? DocumentStatus.PAID : DocumentStatus.PARTIALLY_PAID);
        documentRepository.save(invoice);
        auditService.log("FACTURE_REGLEE", "CommercialDocument", invoice.getId(),
                invoice.getNumber() + " / " + amount + " / recu " + receipt.getNumber());
        return toPaymentDto(payment);
    }

    /** DOC-06 : reception partielle ou totale d'un bon de commande fournisseur. */
    @Transactional
    public DocumentDtos.DocumentDto receive(Long id, DocumentDtos.ReceiveRequest request) {
        CommercialDocument order = requireDocument(id);
        if (order.getType() != DocumentType.BON_COMMANDE) {
            throw ApiException.conflict("Seul un bon de commande peut etre receptionne.");
        }
        if (order.getStatus() != DocumentStatus.SENT && order.getStatus() != DocumentStatus.PARTIALLY_RECEIVED) {
            throw ApiException.conflict("Le bon de commande doit etre envoye pour etre receptionne.");
        }
        LocalDate date = request.date() == null ? LocalDate.now() : request.date();
        for (DocumentDtos.ReceiveLineRequest received : request.lines()) {
            DocumentLine line = order.getLines().stream()
                    .filter(candidate -> candidate.getId().equals(received.lineId()))
                    .findFirst()
                    .orElseThrow(() -> ApiException.badRequest("Ligne de commande inconnue : " + received.lineId()));
            BigDecimal already = Money.nz(line.getReceivedQuantity());
            BigDecimal remaining = line.getQuantity().subtract(already);
            if (received.quantity().compareTo(remaining) > 0) {
                throw ApiException.badRequest("Quantite receptionnee superieure au reste a livrer pour "
                        + line.getDesignation() + " (reste " + remaining.stripTrailingZeros().toPlainString() + ").");
            }
            line.setReceivedQuantity(already.add(received.quantity()));
            if (line.getArticle() != null) {
                stockService.record(line.getArticle(), received.quantity(), StockMovementType.ENTREE,
                        line.getUnitPrice(), "Reception " + order.getNumber(), order.getNumber(), date,
                        order.getNumber());
            }
        }
        boolean complete = order.getLines().stream()
                .allMatch(line -> Money.nz(line.getReceivedQuantity()).compareTo(line.getQuantity()) >= 0);
        order.setStatus(complete ? DocumentStatus.RECEIVED : DocumentStatus.PARTIALLY_RECEIVED);
        documentRepository.save(order);
        auditService.log("BON_COMMANDE_RECEPTIONNE", "CommercialDocument", order.getId(),
                order.getNumber() + " -> " + order.getStatus());
        return toDto(order);
    }

    /** DOC-10 : devis echus, detectes a la demande ou par la tache planifiee. */
    @Transactional
    public int expireOverdueQuotes(LocalDate today) {
        int count = 0;
        for (CommercialDocument quote : documentRepository.findByTypeAndStatus(DocumentType.DEVIS,
                DocumentStatus.SENT)) {
            if (quote.getValidUntil() != null && quote.getValidUntil().isBefore(today)) {
                quote.setStatus(DocumentStatus.EXPIRED);
                documentRepository.save(quote);
                count++;
            }
        }
        return count;
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.PaymentDto> payments(Long invoiceId) {
        return paymentRepository.findByInvoiceIdOrderByPaidAtDescIdDesc(invoiceId).stream()
                .map(this::toPaymentDto).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal paidAmount(CommercialDocument document) {
        return Money.round(Money.nz(paymentRepository.sumByInvoice(document.getId())));
    }

    public BigDecimal balanceDue(CommercialDocument document) {
        return Money.round(Money.nz(document.getTotal()).subtract(paidAmount(document)));
    }

    // ------------------------------------------------------------------ interne

    private void applyHeader(CommercialDocument document, DocumentDtos.CreateDocumentRequest request) {
        Party party = request.partyId() == null ? null : partyRepository.findById(request.partyId())
                .orElseThrow(() -> ApiException.notFound("Tiers introuvable : " + request.partyId()));
        if (party != null) {
            PartyType expected = document.getType() == DocumentType.BON_COMMANDE
                    ? PartyType.FOURNISSEUR : PartyType.CLIENT;
            if (party.getType() != expected) {
                throw ApiException.badRequest("Le document " + document.getType()
                        + " attend un tiers de type " + expected + ". Adaptation necessaire pour "
                        + party.getName() + ".");
            }
            if (!party.isActive()) {
                throw ApiException.badRequest("Le tiers " + party.getName() + " est desactive.");
            }
        }
        document.setParty(party);
        Project project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> ApiException.notFound("Chantier introuvable : " + request.projectId()));
        }
        document.setProject(project);
        LocalDate issueDate = request.issueDate() == null ? LocalDate.now() : request.issueDate();
        document.setIssueDate(issueDate);
        document.setDueDate(request.dueDate() != null ? request.dueDate()
                : (document.getType() == DocumentType.FACTURE ? issueDate.plusDays(30) : null));
        document.setValidUntil(request.validUntil() != null ? request.validUntil()
                : (document.getType() == DocumentType.DEVIS ? issueDate.plusDays(30) : null));
        document.setGlobalDiscountRate(Money.nz(request.discountRate()));
        document.setNotes(request.notes());
        document.setExternalReference(request.externalReference());
    }

    private void replaceLines(CommercialDocument document, List<DocumentDtos.LineRequest> requests) {
        List<DocumentLine> lines = new ArrayList<>();
        for (DocumentDtos.LineRequest request : requests) {
            Article article = null;
            if (request.articleId() != null) {
                article = articleRepository.findById(request.articleId())
                        .orElseThrow(() -> ApiException.notFound("Article introuvable : " + request.articleId()));
            }
            DocumentLine line = new DocumentLine();
            line.setArticle(article);
            line.setDesignation(request.designation());
            line.setQuantity(Money.nz(request.quantity()));
            line.setUnitPrice(Money.round(Money.nz(request.unitPrice())));
            line.setDiscountRate(Money.nz(request.discountRate()));
            line.setVatRate(resolveVatRate(request.vatRate(), article));
            lines.add(line);
        }
        document.clearLines();
        for (DocumentLine line : lines) {
            document.addLine(line);
        }
        recalculate(document);
    }

    private BigDecimal resolveVatRate(BigDecimal requested, Article article) {
        if (requested != null) {
            return requested;
        }
        if (!settingsService.current().isVatEnabled()) {
            return BigDecimal.ZERO;
        }
        if (article != null && article.getVatRate() != null) {
            return article.getVatRate();
        }
        return settingsService.current().getDefaultVatRate();
    }

    private void recalculate(CommercialDocument document) {
        DocumentCalculator.Totals totals = DocumentCalculator.calculate(document.getLines(),
                document.getGlobalDiscountRate());
        document.setSubtotal(totals.subtotal());
        document.setDiscountAmount(totals.discountAmount());
        document.setTaxTotal(totals.taxTotal());
        document.setTotal(totals.total());
    }

    private void applyStock(CommercialDocument document) {
        if (!document.isStockImpact() || document.isStockApplied()) {
            return;
        }
        for (DocumentLine line : document.getLines()) {
            if (line.getArticle() == null) {
                continue;
            }
            stockService.record(line.getArticle(), line.getQuantity().negate(), StockMovementType.SORTIE,
                    line.getUnitPrice(), "Vente comptoir " + document.getNumber(), document.getNumber(),
                    document.getIssueDate(), document.getNumber());
        }
        document.setStockApplied(true);
    }

    private void reverseStock(CommercialDocument document) {
        if (!document.isStockApplied()) {
            return;
        }
        String reference = "ANNULATION-" + document.getNumber();
        for (DocumentLine line : document.getLines()) {
            if (line.getArticle() == null) {
                continue;
            }
            stockService.record(line.getArticle(), line.getQuantity(), StockMovementType.ENTREE,
                    line.getUnitPrice(), "Contre-passation annulation " + document.getNumber(),
                    reference, LocalDate.now(), reference);
        }
        document.setStockApplied(false);
    }

    private void reverseReception(CommercialDocument order) {
        String reference = "ANNULATION-" + (order.getNumber() == null ? order.getId() : order.getNumber());
        for (DocumentLine line : order.getLines()) {
            BigDecimal received = Money.nz(line.getReceivedQuantity());
            if (line.getArticle() == null || received.signum() <= 0) {
                continue;
            }
            stockService.record(line.getArticle(), received.negate(), StockMovementType.SORTIE,
                    line.getUnitPrice(), "Retour fournisseur apres annulation",
                    reference, LocalDate.now(), reference);
            line.setReceivedQuantity(BigDecimal.ZERO);
        }
    }

    private CommercialDocument requireStatus(Long id, DocumentType type, DocumentStatus status) {
        CommercialDocument document = requireDocument(id);
        if (document.getType() != type || document.getStatus() != status) {
            throw ApiException.conflict("Operation impossible : document " + document.getType()
                    + " au statut " + document.getStatus() + ", attendu " + type + " " + status + ".");
        }
        return document;
    }

    private String describeParty(CommercialDocument document) {
        return document.getParty() == null ? "sans tiers" : document.getParty().getName();
    }

    public DocumentDtos.DocumentDto toDto(CommercialDocument document) {
        List<DocumentDtos.LineDto> lines = document.getLines().stream().map(line ->
                new DocumentDtos.LineDto(line.getId(),
                        line.getArticle() == null ? null : line.getArticle().getId(),
                        line.getArticle() == null ? null : line.getArticle().getCode(),
                        line.getDesignation(), line.getQuantity(), line.getUnitPrice(),
                        line.getDiscountRate(), line.getVatRate(), line.getReceivedQuantity(),
                        line.netAmount(), line.taxAmount(),
                        Money.round(line.netAmount().add(line.taxAmount())))).toList();
        List<DocumentDtos.PaymentDto> payments = document.getType() == DocumentType.FACTURE
                ? paymentRepository.findByInvoiceIdOrderByPaidAtDescIdDesc(document.getId()).stream()
                .map(this::toPaymentDto).toList()
                : List.of();
        BigDecimal paid = payments.stream().map(DocumentDtos.PaymentDto::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DocumentDtos.DocumentDto(document.getId(), document.getType().name(),
                document.getNumber(), document.getParty() == null ? null : document.getParty().getId(),
                document.getParty() == null ? null : document.getParty().getName(),
                document.getStatus().name(), document.getIssueDate(), document.getDueDate(),
                document.getValidUntil(), document.getSubtotal(), document.getGlobalDiscountRate(),
                document.getDiscountAmount(), document.getTaxTotal(), document.getTotal(),
                Money.round(paid), Money.round(Money.nz(document.getTotal()).subtract(paid)),
                document.getNotes(), document.getCancelReason(),
                document.getSourceDocument() == null ? null : document.getSourceDocument().getId(),
                document.getSourceDocument() == null ? null : document.getSourceDocument().getNumber(),
                document.getProject() == null ? null : document.getProject().getId(),
                document.getProject() == null ? null : document.getProject().getCode(),
                document.getExternalReference(), document.getCreatedAt(), document.getCreatedBy(),
                lines, payments);
    }

    public DocumentDtos.PaymentDto toPaymentDto(Payment payment) {
        return new DocumentDtos.PaymentDto(payment.getId(), payment.getNumber(), payment.getAmount(),
                payment.getMethod().name(), payment.getReference(), payment.getPaidAt(),
                payment.getReceipt() == null ? null : payment.getReceipt().getId(),
                payment.getReceipt() == null ? null : payment.getReceipt().getNumber(),
                payment.getTreasuryEntry() == null ? null : payment.getTreasuryEntry().getId());
    }

    @Transactional(readOnly = true)
    public List<CommercialDocument> invoicesForProject(Long projectId) {
        return documentRepository.findByProjectIdAndTypeAndStatusNot(projectId, DocumentType.FACTURE,
                DocumentStatus.CANCELLED);
    }

    @Transactional(readOnly = true)
    public List<DocumentDtos.DocumentDto> overdueInvoices() {
        return documentRepository.findByTypeAndStatusInAndDueDateBefore(DocumentType.FACTURE,
                        List.of(DocumentStatus.ISSUED, DocumentStatus.PARTIALLY_PAID), LocalDate.now())
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CommercialDocument> openOrders() {
        return documentRepository.findByTypeAndStatusIn(DocumentType.BON_COMMANDE, ORDER_OPEN);
    }
}
