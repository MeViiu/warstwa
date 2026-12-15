package pl.warstwa.app.domain;

import java.time.LocalDate;

/** Gotowe okresy raportu sprzedaży; daty liczone od dzisiejszego dnia, oba końce włącznie. */
public enum ReportPeriod {
    LAST_7_DAYS("7 dni"),
    LAST_30_DAYS("30 dni"),
    THIS_MONTH("Ten miesiąc"),
    PREVIOUS_MONTH("Poprzedni miesiąc");

    private final String label;

    ReportPeriod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public LocalDate from(LocalDate today) {
        return switch (this) {
            case LAST_7_DAYS -> today.minusDays(6);
            case LAST_30_DAYS -> today.minusDays(29);
            case THIS_MONTH -> today.withDayOfMonth(1);
            case PREVIOUS_MONTH -> today.minusMonths(1).withDayOfMonth(1);
        };
    }

    public LocalDate to(LocalDate today) {
        return this == PREVIOUS_MONTH ? today.withDayOfMonth(1).minusDays(1) : today;
    }
}
