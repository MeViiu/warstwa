package pl.warstwa.api.web.inventory;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.inventory.ProductCommand;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;

import java.math.BigDecimal;

/**
 * Pola sklepu (kategoria, opisy, wygląd, wyróżnienie, czas wykonania) i personalizacji są opcjonalne
 * i mają wartości domyślne. Personalizacja jest wyłączona, gdy {@code personalizationMaxLength} jest pusty albo 0.
 */
public record ProductRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 120) String nameEn,
        @NotNull @Positive BigDecimal price,
        @NotNull @PositiveOrZero BigDecimal quantity,
        @NotNull @PositiveOrZero BigDecimal minQuantity,
        @Size(max = 60) String location,
        ProductCategory category,
        @Size(max = Product.MAX_DESCRIPTION) String description,
        @Size(max = Product.MAX_DESCRIPTION) String descriptionEn,
        FilamentMaterial material,
        @Size(max = 40) String color,
        Boolean featured,
        @Min(1) @Max(Product.MAX_LEAD_TIME_DAYS) Integer leadTimeDays,
        @Size(max = Personalization.MAX_LABEL) String personalizationLabel,
        @Size(max = Personalization.MAX_LABEL) String personalizationLabelEn,
        @Min(0) @Max(Personalization.MAX_TEXT) Integer personalizationMaxLength,
        Boolean personalizationRequired,
        @PositiveOrZero @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal personalizationSurcharge) {

    public ProductCommand toCommand() {
        ShopListing listing = new ShopListing(category, description, descriptionEn, material, color,
                Boolean.TRUE.equals(featured), leadTimeDays == null ? Product.DEFAULT_LEAD_TIME_DAYS : leadTimeDays);
        Personalization personalization = new Personalization(personalizationLabel, personalizationLabelEn,
                personalizationMaxLength == null ? 0 : personalizationMaxLength,
                Boolean.TRUE.equals(personalizationRequired), personalizationSurcharge);
        return new ProductCommand(sku, name, nameEn, price, quantity, minQuantity, location, listing, personalization);
    }
}
