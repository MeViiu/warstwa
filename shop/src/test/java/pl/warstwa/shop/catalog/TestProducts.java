package pl.warstwa.shop.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Produkty do testów: tylko pola istotne dla danego testu, reszta ma rozsądne wartości. */
public final class TestProducts {

    public static final Instant NOW = Instant.parse("2026-11-04T12:00:00Z");

    private TestProducts() {
    }

    public static CatalogProduct simple(String sku, String name, String nameEn, String price, String availability, int inStock) {
        return new CatalogProduct(sku, name, nameEn, new BigDecimal(price), availability, inStock,
                "OTHER", null, null, null, null, false, 3, List.of(), NOW.minusSeconds(86_400L * 90), null);
    }

    /** Brelok z imieniem: napis wymagany, do 8 znaków, dopłata 3 zł. */
    public static CatalogProduct personalized(String sku, int inStock) {
        return new CatalogProduct(sku, "Brelok z imieniem", "Name Keyring", new BigDecimal("12.00"), "IN_STOCK", inStock,
                "KEYRINGS", null, null, "PLA", null, false, 2, List.of(), NOW.minusSeconds(86_400L * 90),
                new ProductPersonalization("Imię na breloku", "Name on the keyring", 8, true, new BigDecimal("3.00")));
    }

    public static CatalogProduct listed(String sku, String name, String price, int inStock, String category,
                                        String material, boolean featured, int daysOld, Long... imageIds) {
        return new CatalogProduct(sku, name, name + " EN", new BigDecimal(price), inStock > 0 ? "IN_STOCK" : "MADE_TO_ORDER",
                inStock, category, "Opis " + name, null, material, "czarny", featured, 4, List.of(imageIds),
                NOW.minusSeconds(86_400L * daysOld), null);
    }
}
