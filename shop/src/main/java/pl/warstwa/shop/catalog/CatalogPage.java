package pl.warstwa.shop.catalog;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Jedna strona wyników katalogu.
 *
 * @param categoryCounts ile produktów jest w każdej kategorii przy pozostałych filtrach
 * @param materialCounts ile produktów jest z każdego materiału przy pozostałych filtrach
 */
public record CatalogPage(List<CatalogProduct> items, int page, int totalPages, int total,
                          Map<String, Long> categoryCounts, Map<String, Long> materialCounts) {

    public boolean hasPrevious() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < totalPages;
    }

    public List<Integer> pageNumbers() {
        return IntStream.rangeClosed(1, totalPages).boxed().toList();
    }
}
