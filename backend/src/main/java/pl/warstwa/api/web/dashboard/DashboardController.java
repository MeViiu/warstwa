package pl.warstwa.api.web.dashboard;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.dashboard.Dashboard;
import pl.warstwa.api.application.dashboard.DashboardService;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;

/** Pulpit: liczby i alerty dopasowane do roli zalogowanego pracownika. */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.STAFF)
    public Dashboard dashboard() {
        return service.build(CurrentUser.role().orElseThrow());
    }
}
