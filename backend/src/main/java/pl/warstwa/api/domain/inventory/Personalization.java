package pl.warstwa.api.domain.inventory;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Personalizacja produktu, np. imię na breloku albo napis na doniczce. Wyłączona, gdy {@code maxLength} wynosi 0.
 *
 * @param label     o co pytamy klienta, np. „Imię na breloku”
 * @param labelEn   to samo po angielsku; gdy puste, sklep pokazuje polskie
 * @param maxLength najdłuższy tekst klienta w znakach
 * @param required  czy bez tekstu nie da się kupić produktu
 * @param surcharge dopłata do sztuki z napisem
 */
public record Personalization(String label, String labelEn, int maxLength, boolean required, BigDecimal surcharge) {

    public static final int MAX_TEXT = 40;
    public static final int MAX_LABEL = 60;
    public static final BigDecimal MAX_SURCHARGE = new BigDecimal("1000");
    public static final Personalization NONE = new Personalization(null, null, 0, false, BigDecimal.ZERO);

    /**
     * Litery (także z ogonkami), cyfry, spacja i kilka znaków interpunkcyjnych. Bez emoji i znaków sterujących:
     * napis trafia do modelu 3D, a nie każdy znak da się wydrukować.
     */
    private static final Pattern ALLOWED = Pattern.compile("[\\p{L}\\p{N} .,!?&'+#@:()/\"-]+");

    public Personalization {
        if (maxLength == 0) {
            label = null;
            labelEn = null;
            required = false;
            surcharge = BigDecimal.ZERO;
        } else {
            label = trimmed(label);
            labelEn = trimmed(labelEn);
            if (maxLength < 0 || maxLength > MAX_TEXT) {
                throw new InvalidOperationException("Napis może mieć od 1 do " + MAX_TEXT + " znaków");
            }
            if (label == null || label.length() > MAX_LABEL || labelEn != null && labelEn.length() > MAX_LABEL) {
                throw new InvalidOperationException("Podaj pytanie do klienta, np. „Imię na breloku” (do "
                        + MAX_LABEL + " znaków)");
            }
            surcharge = surcharge == null ? BigDecimal.ZERO : surcharge;
            if (surcharge.signum() < 0 || surcharge.scale() > 2 || surcharge.compareTo(MAX_SURCHARGE) > 0) {
                throw new InvalidOperationException("Dopłata musi wynosić od 0 do " + MAX_SURCHARGE + " zł, w groszach");
            }
        }
    }

    public boolean enabled() {
        return maxLength > 0;
    }

    /**
     * Sprawdza tekst klienta i zwraca go w postaci do zapisu (bez zbędnych spacji); null, gdy klient nic nie wpisał.
     */
    public String accept(String text) {
        String value = text == null ? "" : Normalizer.normalize(text, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
        if (value.isEmpty()) {
            if (required) {
                throw new InvalidOperationException("Wpisz tekst personalizacji: " + label);
            }
            return null;
        }
        if (!enabled()) {
            throw new InvalidOperationException("Tego produktu nie da się spersonalizować");
        }
        if (value.codePointCount(0, value.length()) > maxLength) {
            throw new InvalidOperationException("Tekst personalizacji może mieć najwyżej " + maxLength + " znaków");
        }
        if (!ALLOWED.matcher(value).matches()) {
            throw new InvalidOperationException("Tekst personalizacji może zawierać litery, cyfry, spacje "
                    + "i znaki . , ! ? & ' + # @ : ( ) / \" -");
        }
        return value;
    }

    /** Cena sztuki: z napisem doliczamy dopłatę. {@code acceptedText} pochodzi z {@link #accept(String)}. */
    public BigDecimal unitPrice(BigDecimal basePrice, String acceptedText) {
        return acceptedText == null ? basePrice : basePrice.add(surcharge);
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
