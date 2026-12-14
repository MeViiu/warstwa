package pl.warstwa.shop.catalog;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Produkt z publicznego API: tylko dane, które może zobaczyć klient.
 *
 * @param category     kategoria (np. KEYRINGS); nazwy kategorii są w plikach tłumaczeń sklepu
 * @param leadTimeDays ile dni roboczych trwa wykonanie, gdy produktu nie ma na półce
 * @param imageIds        zdjęcia w kolejności galerii; pierwsze jest zdjęciem głównym
 * @param personalization napis klienta na produkcie (np. imię na breloku); null, gdy produktu nie da się spersonalizować
 */
public record CatalogProduct(String sku, String name, String nameEn, BigDecimal price, String availability, int inStock,
                             String category, String description, String descriptionEn, String material, String color,
                             boolean featured, int leadTimeDays, List<Long> imageIds, Instant createdAt,
                             ProductPersonalization personalization) {

    /** Tyle samo przyjmuje serwer w jednej pozycji zamówienia. */
    public static final int MAX_PER_ORDER_LINE = 50;

    /** Tak długo produkt ma w sklepie oznaczenie „Nowość”. */
    static final Duration NEW_FOR = Duration.ofDays(30);

    private static final int SWATCHES = 6;

    public CatalogProduct {
        imageIds = imageIds == null ? List.of() : List.copyOf(imageIds);
        category = category == null ? "OTHER" : category;
    }

    public String displayName(Locale locale) {
        return english(locale) && hasText(nameEn) ? nameEn : name;
    }

    /** Opis w języku strony; gdy brakuje angielskiego, sklep pokazuje polski. */
    public String displayDescription(Locale locale) {
        return english(locale) && hasText(descriptionEn) ? descriptionEn : description;
    }

    public boolean hasDescription() {
        return hasText(description) || hasText(descriptionEn);
    }

    /** W koszyku mogą być tylko produkty leżące na półce. */
    public boolean orderable() {
        return inStock > 0;
    }

    /** Bez napisu nie da się kupić, więc szybkie „Do koszyka” z listy prowadzi na kartę produktu. */
    public boolean needsPersonalization() {
        return personalization != null && personalization.required();
    }

    public int maxOrderQuantity() {
        return Math.min(inStock, MAX_PER_ORDER_LINE);
    }

    public String availabilityKey() {
        return "availability." + availability;
    }

    public String categoryKey() {
        return "category." + category;
    }

    public boolean hasImages() {
        return !imageIds.isEmpty();
    }

    public Long mainImageId() {
        return hasImages() ? imageIds.get(0) : null;
    }

    public boolean isNew(Instant now) {
        return createdAt != null && createdAt.isAfter(now.minus(NEW_FOR));
    }

    /** Kolor ilustracji produktu bez zdjęcia, stały dla danego SKU. */
    public int swatch() {
        return Math.floorMod(sku.hashCode(), SWATCHES);
    }

    public boolean matches(String query, Locale locale) {
        if (!hasText(query)) {
            return true;
        }
        String needle = query.trim().toLowerCase(locale);
        return contains(displayName(locale), needle, locale)
                || contains(name, needle, locale)
                || contains(sku, needle, locale)
                || contains(displayDescription(locale), needle, locale)
                || contains(color, needle, locale)
                || contains(material, needle, locale);
    }

    private static boolean contains(String text, String needle, Locale locale) {
        return text != null && text.toLowerCase(locale).contains(needle);
    }

    private static boolean english(Locale locale) {
        return "en".equals(locale.getLanguage());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
