package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public record DashboardDto(
        BigDecimal salesToday,
        Integer ordersToHandle,
        Integer printersRunning,
        Integer printersTotal,
        Integer lowMaterials,
        List<Alert> alerts
) {
    public record Alert(String severity, String message) {
    }

    public List<Alert> safeAlerts() {
        return alerts == null ? Collections.emptyList() : alerts;
    }
}