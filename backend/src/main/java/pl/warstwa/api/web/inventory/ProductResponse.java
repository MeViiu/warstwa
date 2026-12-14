package pl.warstwa.api.web.inventory;

import pl.warstwa.api.domain.inventory.Availability;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String nameEn,
        BigDecimal price,
        BigDecimal quantity,
        BigDecimal minQuantity,
        boolean low,
        Availability availability,
        String location,
        ProductCategory category,
        String description,
        String descriptionEn,
        FilamentMaterial material,
        String color,
        boolean featured,
        int leadTimeDays,
        String personalizationLabel,
        String personalizationLabelEn,
        int personalizationMaxLength,
        boolean personalizationRequired,
        BigDecimal personalizationSurcharge,
        List<Long> imageIds,
        Instant deletedAt) {

    public static ProductResponse from(Product product, List<Long> imageIds) {
        ShopListing listing = product.shopListing();
        Personalization personalization = product.personalization();
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getNameEn(),
                product.getPrice(),
                product.getQuantity(),
                product.getMinQuantity(),
                product.isLow(),
                product.availability(),
                product.getLocation(),
                listing.category(),
                listing.description(),
                listing.descriptionEn(),
                listing.material(),
                listing.color(),
                listing.featured(),
                listing.leadTimeDays(),
                personalization.label(),
                personalization.labelEn(),
                personalization.maxLength(),
                personalization.required(),
                personalization.surcharge(),
                imageIds,
                product.getDeletedAt());
    }
}
