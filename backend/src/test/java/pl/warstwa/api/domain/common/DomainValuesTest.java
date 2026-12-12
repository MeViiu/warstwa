package pl.warstwa.api.domain.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class DomainValuesTest {

    @Test
    void insufficientStockMessageShowsRequestedAndAvailableAmounts() {
        var e = new InsufficientStockException("PLA czarny", new BigDecimal("250.00"), new BigDecimal("40.5"), StockUnit.GRAM);

        assertThat(e).hasMessage("Za mało: PLA czarny (potrzeba 250 g, dostępne 40.5 g)");
    }

    @Test
    void notFoundMessageNamesEntityAndKey() {
        assertThat(new NotFoundException("Filament", 7L)).hasMessage("Filament o id 7 nie istnieje");
        assertThat(new NotFoundException("Zamówienie", "ZAM-1")).hasMessage("Zamówienie ZAM-1 nie istnieje");
    }

    @Test
    void onlyWeightAndVolumeUnitsAllowFractions() {
        assertThat(StockUnit.GRAM.allowsFractions()).isTrue();
        assertThat(StockUnit.MILLILITER.allowsFractions()).isTrue();
        assertThat(StockUnit.PIECE.allowsFractions()).isFalse();
        assertThat(StockUnit.PIECE.symbol()).isEqualTo("szt.");
    }

    @Test
    void missingCustomerLanguageDefaultsToPolish() {
        assertThat(CustomerLanguage.orDefault(null)).isEqualTo(CustomerLanguage.PL);
        assertThat(CustomerLanguage.orDefault(CustomerLanguage.EN)).isEqualTo(CustomerLanguage.EN);
        assertThat(CustomerLanguage.EN.pathSegment()).isEqualTo("en");
        assertThat(CustomerLanguage.PL.locale()).isEqualTo(Locale.forLanguageTag("pl-PL"));
    }
}
