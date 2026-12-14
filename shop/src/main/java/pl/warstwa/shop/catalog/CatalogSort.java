package pl.warstwa.shop.catalog;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/** Kolejność produktów w katalogu. Każda wartość sama buduje swoje porównanie. */
public enum CatalogSort {
    RECOMMENDED("recommended") {
        @Override
        public Comparator<CatalogProduct> comparator(Locale locale) {
            return Comparator.comparing(CatalogProduct::featured).reversed()
                    .thenComparing(CatalogProduct::orderable, Comparator.reverseOrder())
                    .thenComparing(NAME.comparator(locale));
        }
    },
    NEWEST("newest") {
        @Override
        public Comparator<CatalogProduct> comparator(Locale locale) {
            return Comparator.comparing(CatalogProduct::createdAt, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(NAME.comparator(locale));
        }
    },
    PRICE_ASC("price-asc") {
        @Override
        public Comparator<CatalogProduct> comparator(Locale locale) {
            return Comparator.comparing(CatalogProduct::price).thenComparing(NAME.comparator(locale));
        }
    },
    PRICE_DESC("price-desc") {
        @Override
        public Comparator<CatalogProduct> comparator(Locale locale) {
            return Comparator.comparing(CatalogProduct::price).reversed().thenComparing(NAME.comparator(locale));
        }
    },
    NAME("name") {
        @Override
        public Comparator<CatalogProduct> comparator(Locale locale) {
            Collator collator = Collator.getInstance(locale);
            return Comparator.comparing(product -> product.displayName(locale), collator);
        }
    };

    private final String param;

    CatalogSort(String param) {
        this.param = param;
    }

    public abstract Comparator<CatalogProduct> comparator(Locale locale);

    public String param() {
        return param;
    }

    public String messageKey() {
        return "sort." + param;
    }

    public static CatalogSort fromParam(String value) {
        for (CatalogSort sort : values()) {
            if (sort.param.equals(value)) {
                return sort;
            }
        }
        return RECOMMENDED;
    }
}
