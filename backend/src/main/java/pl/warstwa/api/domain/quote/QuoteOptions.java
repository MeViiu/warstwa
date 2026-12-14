package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

/**
 * Wybór klienta przy wycenie.
 *
 * @param infillPercent wypełnienie wnętrza modelu (10–100%); ścianki są drukowane zawsze
 * @param scalePercent  skala modelu względem pliku (100 = bez zmian)
 */
public record QuoteOptions(FilamentMaterial material, PrintQuality quality, int infillPercent, int quantity, String color,
                           int scalePercent) {

    public static final int MIN_INFILL = 10;
    public static final int MAX_INFILL = 100;
    public static final int MAX_QUANTITY = 50;
    public static final int MAX_COLOR_LENGTH = 40;
    public static final int MIN_SCALE = 10;
    public static final int MAX_SCALE = 400;

    public QuoteOptions {
        if (material == null) {
            throw new InvalidOperationException("Wybierz materiał");
        }
        quality = quality == null ? PrintQuality.STANDARD : quality;
        if (infillPercent < MIN_INFILL || infillPercent > MAX_INFILL) {
            throw new InvalidOperationException("Wypełnienie musi wynosić od " + MIN_INFILL + " do " + MAX_INFILL + "%");
        }
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new InvalidOperationException("Liczba sztuk: od 1 do " + MAX_QUANTITY);
        }
        if (scalePercent < MIN_SCALE || scalePercent > MAX_SCALE) {
            throw new InvalidOperationException("Skala modelu: od " + MIN_SCALE + " do " + MAX_SCALE + "%");
        }
        color = color == null || color.isBlank() ? null : color.trim();
        if (color != null && color.length() > MAX_COLOR_LENGTH) {
            throw new InvalidOperationException("Nazwa koloru może mieć najwyżej " + MAX_COLOR_LENGTH + " znaków");
        }
    }
}
