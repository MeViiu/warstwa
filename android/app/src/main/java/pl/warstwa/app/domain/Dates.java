package pl.warstwa.app.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Daty z serwera (ISO-8601, UTC) w formacie czytelnym dla pracownika. */
public final class Dates {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private Dates() {
    }

    public static String display(String isoInstant, ZoneId zone) {
        if (isoInstant == null) {
            return "—";
        }
        try {
            return DISPLAY.format(Instant.parse(isoInstant).atZone(zone));
        } catch (DateTimeParseException e) {
            return "—";
        }
    }
}
