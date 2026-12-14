package pl.warstwa.shop.catalog;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Zestawienia na stronę główną i stronę produktu: polecane, nowości, kategorie i podobne produkty. */
public final class Showcase {

    static final int SECTION_SIZE = 4;

    private Showcase() {
    }

    /** Polecane przez sklep; gdy żaden nie jest wyróżniony, te dostępne od ręki. */
    public static List<CatalogProduct> featured(List<CatalogProduct> products, Locale locale) {
        List<CatalogProduct> chosen = products.stream().filter(CatalogProduct::featured).toList();
        return (chosen.isEmpty() ? products : chosen).stream()
                .sorted(CatalogSort.RECOMMENDED.comparator(locale))
                .limit(SECTION_SIZE)
                .toList();
    }

    public static List<CatalogProduct> newest(List<CatalogProduct> products, Locale locale) {
        return products.stream().sorted(CatalogSort.NEWEST.comparator(locale)).limit(SECTION_SIZE).toList();
    }

    public static Map<String, Long> categories(List<CatalogProduct> products) {
        Map<String, Long> counts = new TreeMap<>();
        products.forEach(product -> counts.merge(product.category(), 1L, Long::sum));
        return counts;
    }

    /** Najpierw z tej samej kategorii, potem polecane; nigdy sam produkt. */
    public static List<CatalogProduct> related(CatalogProduct product, List<CatalogProduct> products, Locale locale) {
        Comparator<CatalogProduct> order = CatalogSort.RECOMMENDED.comparator(locale);
        Stream<CatalogProduct> sameCategory = products.stream()
                .filter(other -> other.category().equals(product.category())).sorted(order);
        Stream<CatalogProduct> others = products.stream()
                .filter(other -> !other.category().equals(product.category())).sorted(order);
        return Stream.concat(sameCategory, others)
                .filter(other -> !other.sku().equals(product.sku()))
                .limit(SECTION_SIZE)
                .toList();
    }
}
