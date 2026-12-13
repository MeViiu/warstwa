package pl.warstwa.api.application.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Stan firmy na teraz. Pola, do których rola nie ma dostępu, są puste (null),
 * np. operator druku nie widzi sprzedaży, a sprzedawca drukarek.
 */
public record Dashboard(
        BigDecimal salesToday,
        Long ordersToHandle,
        Integer printersRunning,
        Integer printersTotal,
        Long lowMaterials,
        List<Alert> alerts) {
}
