package pl.warstwa.shop.catalog;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ShowcaseTest {

    private static final Locale PL = Locale.forLanguageTag("pl");

    private final CatalogProduct keyring = TestProducts.listed("BRL", "Brelok", "15.00", 10, "KEYRINGS", "PLA", false, 100, 7L);
    private final CatalogProduct cat = TestProducts.listed("KOT", "Brelok kot", "14.00", 0, "KEYRINGS", "PLA", true, 2);
    private final CatalogProduct planter = TestProducts.listed("DON", "Doniczka", "39.00", 4, "PLANTERS", "PETG", false, 10);
    private final CatalogProduct lamp = TestProducts.listed("LMP", "Lampka", "89.00", 1, "LAMPS", "PLA", true, 50);
    private final List<CatalogProduct> all = List.of(keyring, cat, planter, lamp);

    @Test
    void featuredProductsComeFirstOrInStockWhenNoneAreFeatured() {
        assertThat(Showcase.featured(all, PL)).containsExactly(lamp, cat);
        assertThat(Showcase.featured(List.of(keyring, planter), PL)).containsExactly(keyring, planter);
    }

    @Test
    void newestAreSortedByCreationDate() {
        assertThat(Showcase.newest(all, PL)).containsExactly(cat, planter, lamp, keyring);
    }

    @Test
    void categoriesAreCounted() {
        assertThat(Showcase.categories(all)).isEqualTo(Map.of("KEYRINGS", 2L, "LAMPS", 1L, "PLANTERS", 1L));
    }

    @Test
    void relatedPrefersSameCategoryAndSkipsTheProduct() {
        assertThat(Showcase.related(keyring, all, PL)).containsExactly(cat, lamp, planter);
    }

    @Test
    void productKnowsItsPhotosAndNovelty() {
        Instant now = TestProducts.NOW;

        assertThat(keyring.mainImageId()).isEqualTo(7L);
        assertThat(keyring.hasImages()).isTrue();
        assertThat(cat.mainImageId()).isNull();
        assertThat(cat.isNew(now)).isTrue();
        assertThat(keyring.isNew(now)).isFalse();
        assertThat(TestProducts.listed("X", "X", "1", 1, "HOME", null, false, 30).isNew(now)).isFalse();
        assertThat(TestProducts.listed("Y", "Y", "1", 1, "HOME", null, false, 29).isNew(now)).isTrue();
        assertThat(keyring.categoryKey()).isEqualTo("category.KEYRINGS");
    }
}
