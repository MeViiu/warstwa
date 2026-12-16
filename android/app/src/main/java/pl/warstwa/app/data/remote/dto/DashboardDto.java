package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public record DashboardDto(
        BigDecimal salesToday,
        Long ordersToHandle,
        Integer printersRunning,
        Integer printersTotal,
        Long lowMaterials,
        List<Alert> alerts
) {
    public record Alert(String severity, String code, String message) {
    }

    public List<Alert> safeAlerts() {
        return alerts == null ? Collections.emptyList() : alerts;
    }
}