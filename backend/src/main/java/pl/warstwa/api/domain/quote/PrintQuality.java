package pl.warstwa.api.domain.quote;

import java.math.BigDecimal;

/**
 * Jakość wydruku. Cieńsza warstwa daje gładszą powierzchnię, ale drukarka podaje mniej materiału na godzinę.
 *
 * @param speedFactor mnożnik wydajności drukarki (g/h) względem jakości standardowej
 */
public enum PrintQuality {
    DRAFT("0.28", "1.35"),
    STANDARD("0.20", "1.00"),
    FINE("0.12", "0.60");

    private final BigDecimal layerHeightMm;
    private final BigDecimal speedFactor;

    PrintQuality(String layerHeightMm, String speedFactor) {
        this.layerHeightMm = new BigDecimal(layerHeightMm);
        this.speedFactor = new BigDecimal(speedFactor);
    }

    public BigDecimal layerHeightMm() {
        return layerHeightMm;
    }

    public BigDecimal speedFactor() {
        return speedFactor;
    }
}
