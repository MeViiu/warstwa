package pl.warstwa.api.web.inventory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.inventory.ProductCommand;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 120) String name,
        @NotNull @Positive BigDecimal price,
        @NotNull @PositiveOrZero BigDecimal quantity,
        @NotNull @PositiveOrZero BigDecimal minQuantity,
        @Size(max = 60) String location) {

    public ProductCommand toCommand() {
        return new ProductCommand(sku, name, price, quantity, minQuantity, location);
    }
}