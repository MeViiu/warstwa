package pl.warstwa.desktop.ui.format;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Polskie formaty kwot, dat i wymiarów, jak w aplikacji na telefonie. */
public final class Formats {

    public static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZONE);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZONE);

    private Formats() {
    }

    /** „1 234,50 zł”; brak kwoty jako „–”. */
    public static String money(BigDecimal amount) {
        return amount == null ? "–" : decimal("#,##0.00").format(amount) + " zł";
    }

    public static String number(BigDecimal value) {
        return value == null ? "–" : decimal("#,##0.##").format(value);
    }

    public static String oneDecimal(double value) {
        return decimal("0.0").format(value);
    }

    public static String dateTime(Instant instant) {
        return instant == null ? "–" : DATE_TIME.format(instant);
    }

    public static String time(Instant instant) {
        return instant == null ? "–" : TIME.format(instant);
    }

    /** „60,0 × 20,0 × 10,0 mm”. */
    public static String size(double x, double y, double z) {
        return oneDecimal(x) + " × " + oneDecimal(y) + " × " + oneDecimal(z) + " mm";
    }

    /** Czas druku z godzin, np. „5 h 53 min”. */
    public static String hours(BigDecimal hours) {
        if (hours == null) {
            return "–";
        }
        long minutes = hours.multiply(BigDecimal.valueOf(60)).longValue();
        return minutes < 60 ? minutes + " min" : (minutes / 60) + " h " + (minutes % 60) + " min";
    }

    /** Pusta wartość jako „–”, żeby w szczegółach nie było dziur. */
    public static String text(String value) {
        return value == null || value.isBlank() ? "–" : value;
    }

    private static DecimalFormat decimal(String pattern) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pl-PL"));
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(' ');
        return new DecimalFormat(pattern, symbols);
    }
}
