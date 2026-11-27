package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.common.PageResponse;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import cm.batikinvest.group.service.CustomerRequestService;
import cm.batikinvest.group.web.dto.RequestDtos;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/requests")
@PreAuthorize("hasAnyRole('ADMIN','SERVICE_AGENT','SALES_AGENT','RENTAL_MANAGER','READONLY')")
public class AdminRequestController {

    private static final String WRITERS =
            "hasAnyRole('ADMIN','SERVICE_AGENT','SALES_AGENT','RENTAL_MANAGER')";

    private final CustomerRequestService requests;

    public AdminRequestController(CustomerRequestService requests) {
        this.requests = requests;
    }

    @GetMapping
    public PageResponse<RequestDtos.RequestSummary> search(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) RequestType type,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) Long assignedTo,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return requests.search(status, type, priority, assignedTo, q, from, to, page, size);
    }

    @GetMapping("/{id}")
    public RequestDtos.RequestDetail detail(@PathVariable Long id) {
        return requests.detail(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(WRITERS)
    public RequestDtos.RequestDetail updateStatus(@PathVariable Long id,
                                                  @Valid @RequestBody RequestDtos.StatusUpdateRequest body) {
        return requests.updateStatus(id, body);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize(WRITERS)
    public RequestDtos.RequestDetail assign(@PathVariable Long id,
                                            @RequestBody RequestDtos.AssignRequest body) {
        return requests.assign(id, body);
    }

    @PostMapping("/{id}/notes")
    @PreAuthorize(WRITERS)
    public RequestDtos.NoteDto addNote(@PathVariable Long id,
                                       @Valid @RequestBody RequestDtos.NoteRequest body) {
        return requests.addNote(id, body);
    }

    @GetMapping("/{id}/attachments/{attachmentId}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable Long attachmentId) {
        CustomerRequestService.AttachmentDownload download = requests.loadAttachment(id, attachmentId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.attachment().getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(download.attachment().getContentType()))
                .body(download.resource());
    }

    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) RequestStatus status,
                                         @RequestParam(required = false) RequestType type,
                                         @RequestParam(required = false) Instant from,
                                         @RequestParam(required = false) Instant to) {
        String csv = requests.exportCsv(status, type, from, to);
        byte[] payload = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        String fileName = "demandes-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(payload);
    }
}
