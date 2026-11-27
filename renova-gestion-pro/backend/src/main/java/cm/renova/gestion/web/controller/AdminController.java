package cm.renova.gestion.web.controller;

import cm.renova.gestion.service.AuditService;
import cm.renova.gestion.service.SettingsService;
import cm.renova.gestion.web.dto.AdminDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminController {

    private final SettingsService settingsService;
    private final AuditService auditService;

    @GetMapping("/settings")
    public AdminDtos.SettingsDto settings() {
        return settingsService.get();
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDtos.SettingsDto updateSettings(@Valid @RequestBody AdminDtos.UpdateSettingsRequest request) {
        return settingsService.update(request);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdminDtos.AuditLogDto> audit(@RequestParam(defaultValue = "100") int limit) {
        return auditService.recent(limit);
    }
}
