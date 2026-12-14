package pl.warstwa.shop.catalog;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogModelTest {

    private static final Locale PL = Locale.forLanguageTag("pl");

    private final CatalogProduct planter = TestProducts.simple("DON-SPI-M", "Doniczka Spiral M", "Spiral Planter M", "39.00", "IN_STOCK", 70);
    private final CatalogProduct organiser = TestProducts.simple("ORG-BIURKO", "Organizer na biurko", " ", "59.00", "MADE_TO_ORDER", 0);

    @Test
    void nameFollowsLanguageWithPolishFallback() {
        assertThat(planter.displayName(PL)).isEqualTo("Doniczka Spiral M");
        assertThat(planter.displayName(Locale.ENGLISH)).isEqualTo("Spiral Planter M");
        assertThat(organiser.displayName(Locale.ENGLISH)).isEqualTo("Organizer na biurko");
    }

    @Test
    void orderLimitsFollowStock() {
        assertThat(planter.orderable()).isTrue();
        assertThat(planter.maxOrderQuantity()).isEqualTo(50);
        assertThat(organiser.orderable()).isFalse();
        assertThat(organiser.maxOrderQuantity()).isZero();
        assertThat(planter.availabilityKey()).isEqualTo("availability.IN_STOCK");
    }

    @Test
    void searchMatchesNameInBothLanguagesAndSku() {
        assertThat(planter.matches("spiral", PL)).isTrue();
        assertThat(planter.matches("PLANTER", Locale.ENGLISH)).isTrue();
        assertThat(planter.matches("doniczka", Locale.ENGLISH)).isTrue();
        assertThat(planter.matches("don-spi", PL)).isTrue();
        assertThat(planter.matches("lampka", PL)).isFalse();
        assertThat(planter.matches(" ", PL)).isTrue();
        assertThat(planter.matches(null, PL)).isTrue();
    }

    @Test
    void swatchIsStablePerProduct() {
        assertThat(planter.swatch()).isEqualTo(planter.swatch()).isBetween(0, 5);
    }

    @Test
    void filtersSelectProducts() {
        assertThat(CatalogFilter.ALL.accepts(organiser)).isTrue();
        assertThat(CatalogFilter.IN_STOCK.accepts(planter)).isTrue();
        assertThat(CatalogFilter.IN_STOCK.accepts(organiser)).isFalse();
        assertThat(CatalogFilter.MADE_TO_ORDER.accepts(organiser)).isTrue();
        assertThat(CatalogFilter.MADE_TO_ORDER.accepts(planter)).isFalse();
        assertThat(CatalogFilter.fromParam("now")).isEqualTo(CatalogFilter.IN_STOCK);
        assertThat(CatalogFilter.fromParam("order")).isEqualTo(CatalogFilter.MADE_TO_ORDER);
        assertThat(CatalogFilter.fromParam("cokolwiek")).isEqualTo(CatalogFilter.ALL);
        assertThat(CatalogFilter.IN_STOCK.messageKey()).isEqualTo("filter.now");
    }

    @Test
    void pricesUseLanguageFormat() {
        Prices prices = new Prices();

        assertThat(prices.format(new BigDecimal("1234.5"), PL)).isEqualTo("1 234,50 zł");
        assertThat(prices.format(new BigDecimal("39"), PL)).isEqualTo("39,00 zł");
        assertThat(prices.format(new BigDecimal("1234.5"), Locale.ENGLISH)).isEqualTo("PLN 1,234.50");
    }
}
