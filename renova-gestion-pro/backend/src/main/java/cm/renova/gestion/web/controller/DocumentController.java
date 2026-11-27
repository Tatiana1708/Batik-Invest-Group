package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.CommercialDocument;
import cm.renova.gestion.domain.enums.DocumentType;
import cm.renova.gestion.service.DocumentService;
import cm.renova.gestion.service.PdfService;
import cm.renova.gestion.web.dto.DocumentDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final PdfService pdfService;

    @GetMapping
    public List<DocumentDtos.DocumentDto> list(@RequestParam(required = false) DocumentType type,
                                               @RequestParam(required = false) String status) {
        return documentService.list(type, status);
    }

    @GetMapping("/{id}")
    public DocumentDtos.DocumentDto get(@PathVariable Long id) {
        return documentService.get(id);
    }

    @GetMapping("/{id}/payments")
    public List<DocumentDtos.PaymentDto> payments(@PathVariable Long id) {
        return documentService.payments(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto create(@Valid @RequestBody DocumentDtos.CreateDocumentRequest request) {
        return documentService.create(request);
    }

    /** DOC-02 : seuls les brouillons sont modifiables. */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto update(@PathVariable Long id,
                                           @Valid @RequestBody DocumentDtos.CreateDocumentRequest request) {
        return documentService.update(id, request);
    }

    /** DOC-01 : seuls les brouillons peuvent etre supprimes, un document emis ne l'est jamais. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public void delete(@PathVariable Long id) {
        documentService.deleteDraft(id);
    }

    @PostMapping("/{id}/send")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto send(@PathVariable Long id) {
        return documentService.send(id);
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto accept(@PathVariable Long id) {
        return documentService.accept(id);
    }

    @PostMapping("/{id}/refuse")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto refuse(@PathVariable Long id) {
        return documentService.refuse(id);
    }

    @PostMapping("/{id}/expire")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto expire(@PathVariable Long id) {
        return documentService.expire(id);
    }

    @PostMapping("/{id}/convert")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL','COMPTABLE')")
    public DocumentDtos.DocumentDto convert(@PathVariable Long id) {
        return documentService.convert(id);
    }

    /** DOC-05 : annulation tracee, jamais une suppression. */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE','DIRECTION')")
    public DocumentDtos.DocumentDto cancel(@PathVariable Long id,
                                           @Valid @RequestBody DocumentDtos.CancelRequest request) {
        return documentService.cancel(id, request.reason());
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMPTABLE','COMMERCIAL')")
    public DocumentDtos.PaymentDto pay(@PathVariable Long id,
                                      @Valid @RequestBody DocumentDtos.PayRequest request) {
        return documentService.pay(id, request);
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN','ATELIER','CHEF_CHANTIER','COMMERCIAL')")
    public DocumentDtos.DocumentDto receive(@PathVariable Long id,
                                            @Valid @RequestBody DocumentDtos.ReceiveRequest request) {
        return documentService.receive(id, request);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        DocumentDtos.DocumentDto document = documentService.get(id);
        byte[] content = pdfService.documentById(id);
        String name = document.number() == null ? "brouillon" : document.number();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + name + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }
}
