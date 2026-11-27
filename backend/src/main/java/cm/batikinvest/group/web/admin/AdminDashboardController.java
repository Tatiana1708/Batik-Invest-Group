package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.service.DashboardService;
import cm.batikinvest.group.web.dto.AdminDtos;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final DashboardService dashboard;

    public AdminDashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE_AGENT','SALES_AGENT','RENTAL_MANAGER','CONTENT_EDITOR','READONLY')")
    public AdminDtos.Dashboard dashboard() {
        return dashboard.dashboard();
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('ADMIN','READONLY')")
    public List<AdminDtos.AuditEntry> audit(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "30") int size) {
        return dashboard.auditEntries(page, size);
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE_AGENT','SALES_AGENT','RENTAL_MANAGER')")
    public List<AdminDtos.NotificationEntry> notifications() {
        return dashboard.notificationEntries();
    }
}
