package pl.warstwa.shop.catalog;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogQueryTest {

    private static final Locale PL = Locale.forLanguageTag("pl");

    private final CatalogProduct keyring = TestProducts.listed("BRL", "Brelok", "15.00", 10, "KEYRINGS", "PLA", false, 100);
    private final CatalogProduct cat = TestProducts.listed("KOT", "Brelok kot", "14.00", 0, "KEYRINGS", "PLA", true, 2);
    private final CatalogProduct planter = TestProducts.listed("DON", "Doniczka", "39.00", 4, "PLANTERS", "PETG", false, 10);
    private final CatalogProduct lamp = TestProducts.listed("LMP", "Lampka", "89.00", 1, "LAMPS", "PLA", true, 50);
    private final List<CatalogProduct> all = List.of(keyring, cat, planter, lamp);

    private static CatalogQuery query(String q, String category, String material, String availability,
                                      String min, String max, String sort, String page) {
        return CatalogQuery.of(q, category, material, availability, min, max, sort, page);
    }

    private static List<String> skus(CatalogPage page) {
        return page.items().stream().map(CatalogProduct::sku).toList();
    }

    @Test
    void withoutFiltersShowsEverythingRecommendedFirst() {
        CatalogPage page = CatalogQuery.all().apply(all, PL);

        assertThat(skus(page)).containsExactly("LMP", "KOT", "BRL", "DON");
        assertThat(page.total()).isEqualTo(4);
        assertThat(CatalogQuery.all().hasFilters()).isFalse();
        assertThat(CatalogQuery.all().queryString()).isEmpty();
    }

    @Test
    void filtersCombine() {
        CatalogPage page = query("brelok", "keyrings", "pla", "now", null, null, null, null).apply(all, PL);

        assertThat(skus(page)).containsExactly("BRL");
    }

    @Test
    void priceRangeIsInclusive() {
        assertThat(skus(query(null, null, null, null, "14", "39", "price-asc", null).apply(all, PL)))
                .containsExactly("KOT", "BRL", "DON");
        assertThat(skus(query(null, null, null, null, "14,5", null, "price-desc", null).apply(all, PL)))
                .containsExactly("LMP", "DON", "BRL");
    }

    @Test
    void facetCountsIgnoreTheirOwnFilterButRespectOthers() {
        CatalogPage page = query(null, "KEYRINGS", null, "now", null, null, null, null).apply(all, PL);

        assertThat(page.categoryCounts()).isEqualTo(Map.of("KEYRINGS", 1L, "LAMPS", 1L, "PLANTERS", 1L));
        assertThat(page.materialCounts()).isEqualTo(Map.of("PLA", 1L));
    }

    @Test
    void sortsByNameAndNewest() {
        assertThat(skus(query(null, null, null, null, null, null, "name", null).apply(all, PL)))
                .containsExactly("BRL", "KOT", "DON", "LMP");
        assertThat(skus(query(null, null, null, null, null, null, "newest", null).apply(all, PL)))
                .containsExactly("KOT", "DON", "LMP", "BRL");
    }

    @Test
    void pagesHoldTwelveProductsAndClampToLastPage() {
        List<CatalogProduct> many = new ArrayList<>();
        for (int i = 0; i < 26; i++) {
            many.add(TestProducts.listed("P-" + (100 + i), "Produkt " + (100 + i), "10.00", 1, "HOME", null, false, i));
        }

        CatalogPage second = query(null, null, null, null, null, null, "name", "2").apply(many, PL);
        CatalogPage beyond = query(null, null, null, null, null, null, "name", "99").apply(many, PL);

        assertThat(second.items()).hasSize(CatalogQuery.PAGE_SIZE);
        assertThat(second.items().get(0).sku()).isEqualTo("P-112");
        assertThat(second.hasPrevious()).isTrue();
        assertThat(second.hasNext()).isTrue();
        assertThat(beyond.page()).isEqualTo(3);
        assertThat(beyond.items()).hasSize(2);
        assertThat(beyond.hasNext()).isFalse();
        assertThat(beyond.pageNumbers()).containsExactly(1, 2, 3);
    }

    @Test
    void untrustedParametersAreCleaned() {
        CatalogQuery cleaned = query("x".repeat(200), "<script>", "pla'--", "??", "-5", "abc", "evil", "-3");

        assertThat(cleaned.q()).hasSize(CatalogQuery.MAX_QUERY_LENGTH);
        assertThat(cleaned.category()).isNull();
        assertThat(cleaned.material()).isNull();
        assertThat(cleaned.availability()).isEqualTo(CatalogFilter.ALL);
        assertThat(cleaned.minPrice()).isNull();
        assertThat(cleaned.maxPrice()).isNull();
        assertThat(cleaned.sort()).isEqualTo(CatalogSort.RECOMMENDED);
        assertThat(cleaned.page()).isEqualTo(1);
        assertThat(query(null, null, null, null, "100001", null, null, null).minPrice()).isNull();
    }

    @Test
    void linksKeepOtherFiltersAndResetPage() {
        CatalogQuery current = query("brelok kot", "KEYRINGS", "PLA", "now", "10", "50.50", "price-asc", "3");

        assertThat(current.hasFilters()).isTrue();
        assertThat(current.withPage(2)).isEqualTo(
                "?q=brelok%20kot&category=KEYRINGS&material=PLA&availability=now&min=10&max=50.5&sort=price-asc&page=2");
        assertThat(current.withCategory(null)).isEqualTo(
                "?q=brelok%20kot&material=PLA&availability=now&min=10&max=50.5&sort=price-asc");
        assertThat(current.withMaterial("PETG")).contains("material=PETG").doesNotContain("page=");
        assertThat(current.withoutAvailability()).doesNotContain("availability");
        assertThat(current.withoutQuery()).doesNotContain("q=");
        assertThat(current.withoutPrice()).doesNotContain("min=").doesNotContain("max=");
        assertThat(query(null, null, null, null, "10", null, null, null).minPrice()).isEqualByComparingTo(BigDecimal.TEN);
    }
}
