package pl.warstwa.api.web.inventory;

import pl.warstwa.api.domain.inventory.Availability;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        BigDecimal price,
        BigDecimal quantity,
        BigDecimal minQuantity,
        boolean low,
        Availability availability,
        String location,
        Instant deletedAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getPrice(),
                product.getQuantity(),
                product.getMinQuantity(),
                product.isLow(),
                product.availability(),
                product.getLocation(),
                product.getDeletedAt());
    }
}