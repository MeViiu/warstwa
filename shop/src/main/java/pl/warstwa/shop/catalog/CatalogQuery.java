package pl.warstwa.shop.catalog;

import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Wyszukiwanie w katalogu: tekst, kategoria, materiał, dostępność, przedział cen, kolejność i strona.
 * Parametry z adresu są oczyszczane w {@link #of}, więc dalej nie trzeba im nie ufać.
 */
public record CatalogQuery(String q, String category, String material, CatalogFilter availability,
                           BigDecimal minPrice, BigDecimal maxPrice, CatalogSort sort, int page) {

    public static final int PAGE_SIZE = 12;
    static final int MAX_QUERY_LENGTH = 60;
    private static final BigDecimal MAX_PRICE = new BigDecimal("100000");
    private static final Pattern CODE = Pattern.compile("[A-Z_]{1,20}");

    public static CatalogQuery of(String q, String category, String material, String availability,
                                  String minPrice, String maxPrice, String sort, String page) {
        return new CatalogQuery(cleanQuery(q), code(category), code(material), CatalogFilter.fromParam(availability),
                price(minPrice), price(maxPrice), CatalogSort.fromParam(sort), pageNumber(page));
    }

    public static CatalogQuery all() {
        return new CatalogQuery("", null, null, CatalogFilter.ALL, null, null, CatalogSort.RECOMMENDED, 1);
    }

    public CatalogPage apply(List<CatalogProduct> products, Locale locale) {
        List<CatalogProduct> withoutCategory = products.stream().filter(allBut(Facet.CATEGORY, locale)).toList();
        List<CatalogProduct> withoutMaterial = products.stream().filter(allBut(Facet.MATERIAL, locale)).toList();
        List<CatalogProduct> matching = withoutCategory.stream()
                .filter(product -> category == null || category.equals(product.category()))
                .sorted(sort.comparator(locale))
                .toList();
        int totalPages = Math.max(1, (matching.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(page, totalPages);
        List<CatalogProduct> items = matching.subList((current - 1) * PAGE_SIZE,
                Math.min(matching.size(), current * PAGE_SIZE));
        return new CatalogPage(items, current, totalPages, matching.size(),
                counts(withoutCategory, CatalogProduct::category), counts(withoutMaterial, CatalogProduct::material));
    }

    public boolean hasFilters() {
        return !q.isEmpty() || category != null || material != null || availability != CatalogFilter.ALL
                || minPrice != null || maxPrice != null;
    }

    /* Adresy dla linków w katalogu. Każda zmiana filtra wraca na pierwszą stronę. */

    public String withPage(int newPage) {
        return link(new CatalogQuery(q, category, material, availability, minPrice, maxPrice, sort, newPage));
    }

    public String withCategory(String newCategory) {
        return link(new CatalogQuery(q, newCategory, material, availability, minPrice, maxPrice, sort, 1));
    }

    public String withMaterial(String newMaterial) {
        return link(new CatalogQuery(q, category, newMaterial, availability, minPrice, maxPrice, sort, 1));
    }

    public String withoutAvailability() {
        return link(new CatalogQuery(q, category, material, CatalogFilter.ALL, minPrice, maxPrice, sort, 1));
    }

    public String withoutQuery() {
        return link(new CatalogQuery("", category, material, availability, minPrice, maxPrice, sort, 1));
    }

    public String withoutPrice() {
        return link(new CatalogQuery(q, category, material, availability, null, null, sort, 1));
    }

    /** Część adresu po znaku zapytania; tylko ustawione parametry, zakodowane. */
    public String queryString() {
        Map<String, Object> params = new LinkedHashMap<>();
        putIf(params, "q", q.isEmpty() ? null : q);
        putIf(params, "category", category);
        putIf(params, "material", material);
        putIf(params, "availability", availability == CatalogFilter.ALL ? null : availability.param());
        putIf(params, "min", minPrice == null ? null : minPrice.toPlainString());
        putIf(params, "max", maxPrice == null ? null : maxPrice.toPlainString());
        putIf(params, "sort", sort == CatalogSort.RECOMMENDED ? null : sort.param());
        putIf(params, "page", page > 1 ? page : null);
        UriComponentsBuilder builder = UriComponentsBuilder.newInstance();
        params.forEach(builder::queryParam);
        return builder.encode().build().toUriString();
    }

    private static String link(CatalogQuery query) {
        return query.queryString();
    }

    private static void putIf(Map<String, Object> params, String name, Object value) {
        if (value != null) {
            params.put(name, value);
        }
    }

    private enum Facet { CATEGORY, MATERIAL }

    /** Wszystkie warunki poza jednym: dzięki temu liczniki przy kategoriach pokazują, ile da się jeszcze wybrać. */
    private Predicate<CatalogProduct> allBut(Facet skipped, Locale locale) {
        return product -> product.matches(q, locale)
                && availability.accepts(product)
                && (minPrice == null || product.price().compareTo(minPrice) >= 0)
                && (maxPrice == null || product.price().compareTo(maxPrice) <= 0)
                && (skipped == Facet.MATERIAL || material == null || material.equals(product.material()))
                && (skipped == Facet.CATEGORY || category == null || category.equals(product.category()));
    }

    private static Map<String, Long> counts(List<CatalogProduct> products,
                                            Function<CatalogProduct, String> key) {
        Map<String, Long> counts = new TreeMap<>(Comparator.naturalOrder());
        for (CatalogProduct product : products) {
            String value = key.apply(product);
            if (value != null) {
                counts.merge(value, 1L, Long::sum);
            }
        }
        return counts;
    }

    private static String cleanQuery(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.strip();
        return trimmed.length() > MAX_QUERY_LENGTH ? trimmed.substring(0, MAX_QUERY_LENGTH) : trimmed;
    }

    private static String code(String value) {
        if (value == null) {
            return null;
        }
        String upper = value.trim().toUpperCase(Locale.ROOT);
        return CODE.matcher(upper).matches() ? upper : null;
    }

    private static BigDecimal price(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            BigDecimal parsed = new BigDecimal(value.trim().replace(',', '.'));
            return parsed.signum() < 0 || parsed.compareTo(MAX_PRICE) > 0 ? null : parsed.stripTrailingZeros();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int pageNumber(String value) {
        try {
            return Math.max(1, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
