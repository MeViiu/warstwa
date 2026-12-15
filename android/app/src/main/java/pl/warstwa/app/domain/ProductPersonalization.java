package pl.warstwa.app.domain;

import java.math.BigDecimal;

/**
 * Napis klienta na produkcie, np. imię na breloku. Wyłączony, gdy {@code maxLength} wynosi 0.
 *
 * @param label     o co sklep pyta klienta, np. „Imię na breloku”
 * @param labelEn   to samo w angielskiej wersji sklepu (może być puste)
 * @param maxLength najdłuższy napis w znakach
 * @param required  czy bez napisu nie da się kupić produktu
 * @param surcharge dopłata do sztuki z napisem
 */
public record ProductPersonalization(String label, String labelEn, int maxLength, boolean required,
                                     BigDecimal surcharge) {

    /** Tyle znaków napisu przyjmuje serwer. */
    public static final int MAX_TEXT = 40;
    public static final int MAX_LABEL = 60;
    public static final BigDecimal MAX_SURCHARGE = new BigDecimal("1000");
    public static final ProductPersonalization NONE = new ProductPersonalization(null, null, 0, false, BigDecimal.ZERO);

    public boolean enabled() {
        return maxLength > 0;
    }

    public BigDecimal safeSurcharge() {
        return surcharge == null ? BigDecimal.ZERO : surcharge;
    }
}
