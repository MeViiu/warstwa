package pl.warstwa.shop.cart;

import pl.warstwa.shop.catalog.CatalogProduct;

import java.io.Serializable;
import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Koszyk w sesji: tylko SKU, napisy klienta i ilości. Ceny i dostępność są pobierane z serwera przy każdym
 * wyświetleniu, więc nie da się ich podmienić po stronie przeglądarki. Ten sam produkt z różnymi napisami
 * (np. breloki z różnymi imionami) to osobne pozycje.
 */
public class Cart implements Serializable {

    /** Tyle sztuk przyjmuje serwer w jednej pozycji zamówienia. */
    public static final int MAX_PER_PRODUCT = CatalogProduct.MAX_PER_ORDER_LINE;

    /** Tyle pozycji przyjmuje serwer w jednym zamówieniu. */
    public static final int MAX_LINES = 20;

    /** Ile razy w tej sesji można wpisać kod rabatowy (ochrona przed zgadywaniem kodów). */
    public static final int MAX_CODE_ATTEMPTS = 10;

    private final Map<Item, Integer> quantities = new LinkedHashMap<>();
    private String discountCode;
    private int codeAttempts;

    public void add(Item item, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Ilość musi być większa od zera");
        }
        set(item, quantityOf(item) + quantity);
    }

    /** Ustawia ilość; zero usuwa pozycję. */
    public void set(Item item, int quantity) {
        if (quantity <= 0) {
            remove(item);
            return;
        }
        if (quantity > MAX_PER_PRODUCT) {
            throw new IllegalArgumentException("Maksymalnie " + MAX_PER_PRODUCT + " sztuk w jednej pozycji");
        }
        if (!quantities.containsKey(item) && quantities.size() >= MAX_LINES) {
            throw new IllegalArgumentException("Maksymalnie " + MAX_LINES + " pozycji w koszyku");
        }
        quantities.put(item, quantity);
    }

    public void remove(Item item) {
        quantities.remove(item);
    }

    public int quantityOf(Item item) {
        return quantities.getOrDefault(item, 0);
    }

    /** Ile sztuk produktu jest w koszyku łącznie, ze wszystkimi napisami. */
    public int quantityOfProduct(String sku) {
        String key = Item.of(sku).sku();
        return quantities.entrySet().stream().filter(entry -> entry.getKey().sku().equals(key))
                .mapToInt(Map.Entry::getValue).sum();
    }

    public boolean isFull() {
        return quantities.size() >= MAX_LINES;
    }

    public Map<Item, Integer> lines() {
        return Collections.unmodifiableMap(quantities);
    }

    public int itemCount() {
        return quantities.values().stream().mapToInt(Integer::intValue).sum();
    }

    public boolean isEmpty() {
        return quantities.isEmpty();
    }

    public void clear() {
        quantities.clear();
        discountCode = null;
    }

    /** Zapisuje próbę wpisania kodu; false, gdy limit prób w tej sesji jest wyczerpany. */
    public boolean registerCodeAttempt() {
        if (codeAttempts >= MAX_CODE_ATTEMPTS) {
            return false;
        }
        codeAttempts++;
        return true;
    }

    public void useDiscountCode(String code) {
        discountCode = code == null || code.isBlank() ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    public String discountCode() {
        return discountCode;
    }

    /**
     * Pozycja koszyka: produkt i napis klienta (null bez personalizacji). Napis zapisany tak jak na serwerze:
     * bez spacji na końcach i bez podwójnych spacji, więc „Ania” i „ Ania ” to ta sama pozycja.
     */
    public record Item(String sku, String personalization) implements Serializable {

        public Item {
            sku = sku.trim().toUpperCase(Locale.ROOT);
            personalization = personalization == null ? null
                    : Normalizer.normalize(personalization, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
            personalization = personalization == null || personalization.isEmpty() ? null : personalization;
        }

        public static Item of(String sku) {
            return new Item(sku, null);
        }
    }
}
