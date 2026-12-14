package pl.warstwa.shop.catalog;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Personalizacja produktu z serwera, np. imię na breloku.
 *
 * @param maxLength najdłuższy napis w znakach
 * @param required  czy bez napisu nie da się kupić produktu
 * @param surcharge dopłata do sztuki z napisem
 */
public record ProductPersonalization(String label, String labelEn, int maxLength, boolean required, BigDecimal surcharge) {

    /** Te same znaki co na serwerze: litery, cyfry, spacja i kilka znaków interpunkcyjnych (bez emoji). */
    public static final Pattern ALLOWED = Pattern.compile("[\\p{L}\\p{N} .,!?&'+#@:()/\"-]+");

    public ProductPersonalization {
        surcharge = surcharge == null ? BigDecimal.ZERO : surcharge;
    }

    public String displayLabel(Locale locale) {
        return "en".equals(locale.getLanguage()) && labelEn != null && !labelEn.isBlank() ? labelEn : label;
    }

    public boolean hasSurcharge() {
        return surcharge.signum() > 0;
    }
}
