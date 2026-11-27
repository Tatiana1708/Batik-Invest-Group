package cm.batikinvest.group.web;

import cm.batikinvest.group.service.CustomerRequestService;
import cm.batikinvest.group.web.dto.RequestDtos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/public/requests")
public class PublicRequestController {

    private final CustomerRequestService requests;

    public PublicRequestController(CustomerRequestService requests) {
        this.requests = requests;
    }

    @PostMapping
    public ResponseEntity<RequestDtos.CreatedRequest> create(@Valid @RequestBody RequestDtos.CreateRequest body,
                                                             HttpServletRequest servletRequest) {
        RequestDtos.CreatedRequest created = requests.create(body, clientKey(servletRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{reference}")
    public RequestDtos.Tracking track(@PathVariable String reference) {
        return requests.track(reference);
    }

    @PostMapping("/{reference}/attachments")
    public ResponseEntity<RequestDtos.AttachmentDto> upload(@PathVariable String reference,
                                                            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requests.addAttachment(reference, file));
    }

    private String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
