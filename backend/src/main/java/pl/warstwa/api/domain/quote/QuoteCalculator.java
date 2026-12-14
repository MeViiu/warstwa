package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Wycena wydruku z modelu klienta:
 * <pre>
 * gramy   = objętość [cm³] × gęstość × (ścianki 25% + wypełnienie × 75%) × (1 + naddatek)
 * godziny = gramy / (wydajność [g/h] × mnożnik jakości) + przygotowanie
 * koszt   = (filament + prąd + amortyzacja) × sztuki + robocizna za zlecenie
 * cena    = max(koszt × (1 + marża), cena minimalna)
 * termin  = 1 dzień na sprawdzenie modelu + dni druku (godziny wszystkich sztuk ÷ (drukarki × 20 h))
 * </pre>
 * Skala klienta zmienia wymiary liniowo, a objętość z sześcianem skali.
 * To szacunek „jak w krajalnicy”, celowo zaokrąglony w górę dla bezpieczeństwa pracowni.
 */
public class QuoteCalculator {

    static final BigDecimal SHELL_SHARE = new BigDecimal("0.25");
    static final BigDecimal SETUP_HOURS_PER_PIECE = new BigDecimal("0.20");
    static final int PRINTING_HOURS_PER_DAY = 20;
    static final int REVIEW_DAYS = 1;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private static final MathContext PRECISION = MathContext.DECIMAL64;

    public PrintQuote quote(ModelGeometry original, QuoteOptions options, PricingValues pricing) {
        ModelGeometry model = original.scaled(options.scalePercent() / 100.0);
        if (!pricing.offers(options.material())) {
            throw new InvalidOperationException("Nie drukujemy obecnie z materiału " + options.material());
        }
        if (!model.fitsIn(pricing.buildX(), pricing.buildY(), pricing.buildZ())) {
            throw new InvalidModelException("Model jest większy niż stół drukarki (" + pricing.buildX() + " × "
                    + pricing.buildY() + " × " + pricing.buildZ() + " mm). Podziel go na części albo zmniejsz skalę.");
        }
        BigDecimal infill = BigDecimal.valueOf(options.infillPercent()).divide(HUNDRED, PRECISION);
        BigDecimal fill = SHELL_SHARE.add(BigDecimal.ONE.subtract(SHELL_SHARE).multiply(infill));
        BigDecimal waste = BigDecimal.ONE.add(pricing.wastePercent().divide(HUNDRED, PRECISION));
        BigDecimal grams = model.volumeCm3().multiply(options.material().density()).multiply(fill).multiply(waste);
        BigDecimal throughput = pricing.gramsPerHour().multiply(options.quality().speedFactor());
        BigDecimal hours = grams.divide(throughput, PRECISION).add(SETUP_HOURS_PER_PIECE);

        BigDecimal pieces = BigDecimal.valueOf(options.quantity());
        BigDecimal material = grams.divide(THOUSAND, PRECISION).multiply(pricing.pricePerKg().get(options.material()))
                .multiply(pieces);
        BigDecimal energy = hours.multiply(BigDecimal.valueOf(pricing.printerPowerWatts())).divide(THOUSAND, PRECISION)
                .multiply(pricing.energyPricePerKwh()).multiply(pieces);
        BigDecimal machine = hours.multiply(pricing.machineRatePerHour()).multiply(pieces);
        BigDecimal labour = BigDecimal.valueOf(pricing.labourMinutesPerOrder()).divide(MINUTES_PER_HOUR, PRECISION)
                .multiply(pricing.labourRatePerHour());
        BigDecimal cost = material.add(energy).add(machine).add(labour);
        BigDecimal margin = cost.multiply(pricing.marginPercent()).divide(HUNDRED, PRECISION);
        BigDecimal calculated = money(cost.add(margin));
        boolean minimumApplied = calculated.compareTo(pricing.minimumPrice()) < 0;
        BigDecimal price = minimumApplied ? money(pricing.minimumPrice()) : calculated;

        return new PrintQuote(grams.setScale(1, RoundingMode.UP), hours.setScale(2, RoundingMode.UP), money(material),
                money(energy), money(machine), money(labour), money(margin), minimumApplied, price,
                price.divide(pieces, 2, RoundingMode.UP), readyInDays(hours.multiply(pieces), pricing.printerCount()));
    }

    static int readyInDays(BigDecimal totalHours, int printers) {
        double printingDays = totalHours.doubleValue() / ((double) printers * PRINTING_HOURS_PER_DAY);
        return REVIEW_DAYS + Math.max(1, (int) Math.ceil(printingDays));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
