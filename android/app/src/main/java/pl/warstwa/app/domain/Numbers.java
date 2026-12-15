package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Odczyt i zapis liczb w polskim formacie: przecinek dziesiętny, spacja co trzy cyfry. */
public final class Numbers {

    private Numbers() {
    }

    /** Akceptuje "12,5", "12.5" i "1 200"; dla pustego lub błędnego tekstu zwraca null. */
    public static BigDecimal parseDecimal(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim().replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String formatQuantity(BigDecimal value) {
        return value == null ? "—" : format(value, "#,##0.##");
    }

    public static String formatMoney(BigDecimal value) {
        return value == null ? "—" : format(value, "#,##0.00");
    }

    private static String format(BigDecimal value, String pattern) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat(pattern, symbols).format(value);
    }
}
