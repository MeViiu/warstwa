package pl.warstwa.api.web.inventory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;

public record AccessoryRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 60) String category,
        @NotNull @PositiveOrZero BigDecimal quantity,
        @NotNull @PositiveOrZero BigDecimal minQuantity,
        @Size(max = 60) String location,
        @PositiveOrZero BigDecimal purchasePricePerUnit) implements MaterialRequest {

    @Override
    public ProductionMaterial create() {
        Accessory accessory = new Accessory(name, category, quantity, minQuantity, location);
        accessory.changePurchasePrice(purchasePricePerUnit);
        return accessory;
    }

    @Override
    public void applyTo(ProductionMaterial target) {
        if (!(target instanceof Accessory accessory)) {
            throw new InvalidOperationException("Ten materiał nie jest akcesorium");
        }
        accessory.updateDetails(name, minQuantity, location);
        accessory.changeCategory(category);
        if (purchasePricePerUnit != null) {
            accessory.changePurchasePrice(purchasePricePerUnit);
        }
    }

    @Override
    public MaterialRequest withoutPurchasePrice() {
        return new AccessoryRequest(name, category, quantity, minQuantity, location, null);
    }
}
