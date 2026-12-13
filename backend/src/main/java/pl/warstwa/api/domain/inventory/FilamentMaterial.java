package pl.warstwa.api.domain.inventory;

import java.math.BigDecimal;

/** Rodzaj filamentu z gęstością (g/cm³), potrzebną do przeliczenia objętości modelu na gramy. */
public enum FilamentMaterial {
    PLA("1.24"),
    PETG("1.27"),
    ABS("1.04"),
    ASA("1.07"),
    TPU("1.21");

    private final BigDecimal density;

    FilamentMaterial(String density) {
        this.density = new BigDecimal(density);
    }

    public BigDecimal density() {
        return density;
    }
}
