package pl.warstwa.api.domain.report;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Okres raportu: pełne dni w czasie polskim, od {@code from} do {@code to} włącznie, najwyżej rok. */
public record SalesPeriod(LocalDate from, LocalDate to) {

    public static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    static final int MAX_DAYS = 366;

    public SalesPeriod {
        if (from == null || to == null) {
            throw new InvalidOperationException("Podaj początek i koniec okresu");
        }
        if (to.isBefore(from)) {
            throw new InvalidOperationException("Koniec okresu nie może być przed początkiem");
        }
        if (days(from, to) > MAX_DAYS) {
            throw new InvalidOperationException("Raport obejmuje najwyżej " + MAX_DAYS + " dni");
        }
    }

    public int days() {
        return days(from, to);
    }

    public Instant start() {
        return from.atStartOfDay(ZONE).toInstant();
    }

    /** Początek dnia po ostatnim dniu okresu (granica „mniejsze niż”). */
    public Instant end() {
        return to.plusDays(1).atStartOfDay(ZONE).toInstant();
    }

    public static LocalDate dayOf(Instant instant) {
        return LocalDate.ofInstant(instant, ZONE);
    }

    private static int days(LocalDate from, LocalDate to) {
        return (int) ChronoUnit.DAYS.between(from, to) + 1;
    }
}
