package pl.warstwa.api.web.inventory;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.inventory.ProductCommand;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;

import java.math.BigDecimal;

/**
 * Pola sklepu (kategoria, opisy, wygląd, wyróżnienie, czas wykonania) są opcjonalne i mają wartości domyślne.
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
        @Min(1) @Max(Product.MAX_LEAD_TIME_DAYS) Integer leadTimeDays) {

    public ProductCommand toCommand() {
        ShopListing listing = new ShopListing(category, description, descriptionEn, material, color,
                Boolean.TRUE.equals(featured), leadTimeDays == null ? Product.DEFAULT_LEAD_TIME_DAYS : leadTimeDays);
        return new ProductCommand(sku, name, nameEn, price, quantity, minQuantity, location, listing);
    }
}
