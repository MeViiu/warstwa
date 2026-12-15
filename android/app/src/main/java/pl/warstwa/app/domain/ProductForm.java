package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import pl.warstwa.app.data.remote.dto.ProductRequest;

/** Dane z formularza produktu w magazynie sprzedażowym; to te dane widzi potem sklep WWW. */
public final class ProductForm {

    private static final Pattern SKU = Pattern.compile("[A-Z0-9][A-Z0-9-]{1,39}");

    private final String sku;
    private final String name;
    private final String nameEn;
    private final String price;
    private final String quantity;
    private final String minQuantity;
    private final String location;
    private final ShopFields shop;
    private final TextFields text;

    public ProductForm(String sku, String name, String nameEn, String price, String quantity, String minQuantity,
                       String location) {
        this(sku, name, nameEn, price, quantity, minQuantity, location,
                new ShopFields(ProductCategory.OTHER, null, "", "", "", false,
                        String.valueOf(ProductListing.DEFAULT_LEAD_TIME_DAYS)), TextFields.OFF);
    }

    private ProductForm(String sku, String name, String nameEn, String price, String quantity, String minQuantity,
                        String location, ShopFields shop, TextFields text) {
        this.sku = sku == null ? "" : sku.trim().toUpperCase(Locale.ROOT);
        this.name = trimmed(name);
        this.nameEn = trimmed(nameEn);
        this.price = price;
        this.quantity = quantity;
        this.minQuantity = minQuantity;
        this.location = trimmed(location);
        this.shop = shop;
        this.text = text;
    }

    /** Pola sklepu WWW: kategoria, materiał, kolor, opisy PL/EN, wyróżnienie i czas wykonania (w dniach). */
    public ProductForm withShop(ProductCategory category, String material, String color, String description,
                                String descriptionEn, boolean featured, String leadTimeDays) {
        return new ProductForm(sku, name, nameEn, price, quantity, minQuantity, location,
                new ShopFields(category, material, trimmed(color), trimmed(description), trimmed(descriptionEn),
                        featured, trimmed(leadTimeDays)), text);
    }

    /**
     * Napis klienta (np. imię na breloku). Gdy {@code enabled} jest false, pozostałe pola są pomijane.
     * {@code maxLength} i {@code surcharge} to tekst z formularza; pusta dopłata oznacza 0 zł.
     */
    public ProductForm withPersonalization(boolean enabled, String label, String labelEn, String maxLength,
                                           boolean required, String surcharge) {
        return new ProductForm(sku, name, nameEn, price, quantity, minQuantity, location, shop,
                enabled ? new TextFields(true, trimmed(label), trimmed(labelEn), trimmed(maxLength), required,
                        trimmed(surcharge)) : TextFields.OFF);
    }

    /** Pusty wynik oznacza poprawne dane; w przeciwnym razie komunikat dla użytkownika. */
    public Optional<String> validate() {
        if (!SKU.matcher(sku).matches()) {
            return Optional.of("Kod produktu (SKU): 2–40 znaków, litery, cyfry i myślnik, np. BRL-LOGO");
        }
        if (name.isEmpty()) {
            return Optional.of("Podaj nazwę produktu");
        }
        BigDecimal parsedPrice = Numbers.parseDecimal(price);
        if (parsedPrice == null || parsedPrice.signum() <= 0) {
            return Optional.of("Cena musi być większa od zera");
        }
        if (parsedPrice.stripTrailingZeros().scale() > 2) {
            return Optional.of("Cena może mieć najwyżej dwa miejsca po przecinku");
        }
        BigDecimal parsedQuantity = Numbers.parseDecimal(quantity);
        BigDecimal parsedMin = Numbers.parseDecimal(minQuantity);
        if (!isWholeAndNotNegative(parsedQuantity) || !isWholeAndNotNegative(parsedMin)) {
            return Optional.of("Stan i próg podaj w całych sztukach (0 lub więcej)");
        }
        Integer days = leadTimeDays();
        if (days == null || days < 1 || days > ProductListing.MAX_LEAD_TIME_DAYS) {
            return Optional.of("Czas wykonania na zamówienie: od 1 do " + ProductListing.MAX_LEAD_TIME_DAYS + " dni");
        }
        if (shop.description().length() > ProductListing.MAX_DESCRIPTION
                || shop.descriptionEn().length() > ProductListing.MAX_DESCRIPTION) {
            return Optional.of("Opis może mieć najwyżej " + ProductListing.MAX_DESCRIPTION + " znaków");
        }
        return text.enabled() ? validatePersonalization() : Optional.empty();
    }

    private Optional<String> validatePersonalization() {
        if (text.label().isEmpty()) {
            return Optional.of("Podaj, o co sklep ma zapytać klienta, np. „Imię na breloku”");
        }
        if (text.label().length() > ProductPersonalization.MAX_LABEL
                || text.labelEn().length() > ProductPersonalization.MAX_LABEL) {
            return Optional.of("Pytanie do klienta może mieć najwyżej " + ProductPersonalization.MAX_LABEL + " znaków");
        }
        Integer length = maxTextLength();
        if (length == null || length < 1 || length > ProductPersonalization.MAX_TEXT) {
            return Optional.of("Długość napisu: od 1 do " + ProductPersonalization.MAX_TEXT + " znaków");
        }
        BigDecimal surcharge = surcharge();
        if (surcharge == null || surcharge.signum() < 0 || surcharge.compareTo(ProductPersonalization.MAX_SURCHARGE) > 0
                || surcharge.stripTrailingZeros().scale() > 2) {
            return Optional.of("Dopłata za napis: od 0 do 1000 zł, najwyżej dwa miejsca po przecinku");
        }
        return Optional.empty();
    }

    private Integer maxTextLength() {
        try {
            return Integer.parseInt(text.maxLength());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal surcharge() {
        return text.surcharge().isEmpty() ? BigDecimal.ZERO : Numbers.parseDecimal(text.surcharge());
    }

    public ProductRequest toRequest() {
        return new ProductRequest(sku, name, orNull(nameEn), Numbers.parseDecimal(price),
                Numbers.parseDecimal(quantity), Numbers.parseDecimal(minQuantity), orNull(location),
                shop.category().name(), orNull(shop.description()), orNull(shop.descriptionEn()), shop.material(),
                orNull(shop.color()), shop.featured(), leadTimeDays(),
                text.enabled() ? text.label() : null, text.enabled() ? orNull(text.labelEn()) : null,
                text.enabled() ? maxTextLength() : 0, text.enabled() && text.required(),
                text.enabled() ? surcharge() : BigDecimal.ZERO);
    }

    private Integer leadTimeDays() {
        try {
            return Integer.parseInt(shop.leadTimeDays());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isWholeAndNotNegative(BigDecimal value) {
        return value != null && value.signum() >= 0 && value.stripTrailingZeros().scale() <= 0;
    }

    private static String orNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private record TextFields(boolean enabled, String label, String labelEn, String maxLength, boolean required,
                              String surcharge) {

        static final TextFields OFF = new TextFields(false, "", "", "", false, "");
    }

    private record ShopFields(ProductCategory category, String material, String color, String description,
                              String descriptionEn, boolean featured, String leadTimeDays) {
    }
}
