package pl.warstwa.api.domain.quote;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuoteCalculatorTest {

    private final QuoteCalculator calculator = new QuoteCalculator();
    private final PricingValues pricing = PricingValues.defaults();

    private static QuoteOptions pla(PrintQuality quality, int infill, int quantity) {
        return new QuoteOptions(FilamentMaterial.PLA, quality, infill, quantity, null, 100);
    }

    @Test
    void priceAddsFilamentEnergyMachineLabourAndMargin() {
        PrintQuote quote = calculator.quote(TestModels.cube(50), pla(PrintQuality.STANDARD, 20, 2), pricing);

        assertThat(quote.gramsPerPiece()).isEqualByComparingTo("68.2");
        assertThat(quote.hoursPerPiece()).isEqualByComparingTo("5.89");
        assertThat(quote.materialCost()).isEqualByComparingTo("12.28");
        assertThat(quote.energyCost()).isEqualByComparingTo("1.94");
        assertThat(quote.machineCost()).isEqualByComparingTo("29.42");
        assertThat(quote.labourCost()).isEqualByComparingTo("15.00");
        assertThat(quote.margin()).isEqualByComparingTo("20.52");
        assertThat(quote.price()).isEqualByComparingTo("79.16");
        assertThat(quote.unitPrice()).isEqualByComparingTo("39.58");
        assertThat(quote.minimumApplied()).isFalse();
    }

    @Test
    void fineQualityAndFullInfillCostMore() {
        PrintQuote quote = calculator.quote(TestModels.cube(50), pla(PrintQuality.FINE, 100, 1), pricing);

        assertThat(quote.gramsPerPiece()).isEqualByComparingTo("170.5");
        assertThat(quote.hoursPerPiece()).isEqualByComparingTo("23.89");
        assertThat(quote.price()).isEqualByComparingTo("126.88");
        assertThat(calculator.quote(TestModels.cube(50), pla(PrintQuality.DRAFT, 20, 1), pricing).hoursPerPiece())
                .isLessThan(calculator.quote(TestModels.cube(50), pla(PrintQuality.STANDARD, 20, 1), pricing).hoursPerPiece());
    }

    @Test
    void halfScaleUsesAnEighthOfTheFilamentAndQuoteKnowsReadyDate() {
        QuoteOptions half = new QuoteOptions(FilamentMaterial.PLA, PrintQuality.STANDARD, 20, 2, null, 50);

        PrintQuote full = calculator.quote(TestModels.cube(50), pla(PrintQuality.STANDARD, 20, 2), pricing);
        PrintQuote small = calculator.quote(TestModels.cube(50), half, pricing);

        assertThat(small.gramsPerPiece()).isEqualByComparingTo("8.6");
        assertThat(full.gramsPerPiece()).isEqualByComparingTo("68.2");
        assertThat(full.readyInDays()).isEqualTo(2);
        assertThatThrownBy(() -> calculator.quote(TestModels.cube(100),
                new QuoteOptions(FilamentMaterial.PLA, PrintQuality.STANDARD, 20, 1, null, 300), pricing))
                .hasMessageContaining("zmniejsz skalę");
        assertThatThrownBy(() -> new QuoteOptions(FilamentMaterial.PLA, null, 20, 1, null, 5)).hasMessageContaining("Skala");
    }

    @Test
    void readyDateGrowsWithPrintHoursAndShrinksWithPrinters() {
        assertThat(QuoteCalculator.readyInDays(new java.math.BigDecimal("5"), 3)).isEqualTo(2);
        assertThat(QuoteCalculator.readyInDays(new java.math.BigDecimal("61"), 3)).isEqualTo(3);
        assertThat(QuoteCalculator.readyInDays(new java.math.BigDecimal("61"), 1)).isEqualTo(5);
    }

    @Test
    void smallModelCostsAtLeastTheMinimum() {
        PrintQuote quote = calculator.quote(TestModels.cube(20), pla(PrintQuality.STANDARD, 20, 1), pricing);

        assertThat(quote.gramsPerPiece()).isEqualByComparingTo("4.4");
        assertThat(quote.minimumApplied()).isTrue();
        assertThat(quote.price()).isEqualByComparingTo("25.00");
        assertThat(quote.unitPrice()).isEqualByComparingTo("25.00");
    }

    @Test
    void materialWithoutPriceIsNotOffered() {
        QuoteOptions abs = new QuoteOptions(FilamentMaterial.ABS, PrintQuality.STANDARD, 20, 1, null, 100);

        assertThat(pricing.offers(FilamentMaterial.ABS)).isFalse();
        assertThatThrownBy(() -> calculator.quote(TestModels.cube(20), abs, pricing))
                .isInstanceOf(InvalidOperationException.class).hasMessageContaining("ABS");
    }

    @Test
    void modelLargerThanBuildPlateIsRejectedButRotationIsAllowed() {
        ModelGeometry tall = new ModelGeometry(1000, 20, 20, 300, 12);
        ModelGeometry lying = new ModelGeometry(1000, 250, 20, 20, 12);

        assertThatThrownBy(() -> calculator.quote(tall, pla(PrintQuality.STANDARD, 20, 1), pricing))
                .isInstanceOf(InvalidModelException.class).hasMessageContaining("256");
        assertThat(lying.fitsIn(256, 256, 100)).isTrue();
        assertThat(new ModelGeometry(1000, 200, 200, 120, 12).fitsIn(256, 256, 100)).isFalse();
    }

    @Test
    void shippingIsFreeAboveThreshold() {
        assertThat(pricing.shippingPrice(ShippingMethod.PARCEL_LOCKER, new BigDecimal("199.99")))
                .isEqualByComparingTo("14.99");
        assertThat(pricing.shippingPrice(ShippingMethod.COURIER, new BigDecimal("200"))).isEqualByComparingTo("0");
        assertThat(pricing.shippingPrice(ShippingMethod.PICKUP, BigDecimal.ONE)).isEqualByComparingTo("0");
    }

    @Test
    void optionsAreValidated() {
        assertThatThrownBy(() -> pla(PrintQuality.STANDARD, 5, 1)).hasMessageContaining("Wypełnienie");
        assertThatThrownBy(() -> pla(PrintQuality.STANDARD, 20, 51)).hasMessageContaining("sztuk");
        assertThatThrownBy(() -> new QuoteOptions(null, null, 20, 1, null, 100)).hasMessageContaining("materiał");
        assertThat(new QuoteOptions(FilamentMaterial.PLA, null, 20, 1, "  ", 100).quality()).isEqualTo(PrintQuality.STANDARD);
        assertThat(new QuoteOptions(FilamentMaterial.PLA, null, 20, 1, "  ", 100).color()).isNull();
    }

    @Test
    void pricingRejectsNonsense() {
        PricingValues d = PricingValues.defaults();

        assertThatThrownBy(() -> new PricingValues(d.pricePerKg(), new BigDecimal("-1"), 150, d.machineRatePerHour(),
                d.labourRatePerHour(), 15, d.marginPercent(), d.minimumPrice(), d.gramsPerHour(), d.wastePercent(),
                256, 256, 256, d.shippingPrices(), null, 3)).hasMessageContaining("prądu");
        assertThatThrownBy(() -> new PricingValues(d.pricePerKg(), d.energyPricePerKwh(), 150, d.machineRatePerHour(),
                d.labourRatePerHour(), 15, d.marginPercent(), d.minimumPrice(), BigDecimal.ZERO, d.wastePercent(),
                256, 256, 256, d.shippingPrices(), null, 3)).hasMessageContaining("Wydajność");
        assertThatThrownBy(() -> new PricingValues(d.pricePerKg(), d.energyPricePerKwh(), 150, d.machineRatePerHour(),
                d.labourRatePerHour(), 15, d.marginPercent(), d.minimumPrice(), d.gramsPerHour(), d.wastePercent(),
                256, 256, 256, java.util.Map.of(), null, 3)).hasMessageContaining("dostawy");
    }
}
