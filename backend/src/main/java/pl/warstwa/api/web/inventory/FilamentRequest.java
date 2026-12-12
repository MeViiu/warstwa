package pl.warstwa.api.web.inventory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;

public record FilamentRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull FilamentMaterial material,
        @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "format #RRGGBB") String colorHex,
        @NotNull @PositiveOrZero BigDecimal quantity,
        @NotNull @PositiveOrZero BigDecimal minQuantity,
        @Size(max = 60) String location,
        @Size(max = 64) String qrCode,
        @PositiveOrZero BigDecimal purchasePricePerUnit) implements MaterialRequest {

    @Override
    public ProductionMaterial create() {
        Filament filament = new Filament(name, material, colorHex, quantity, minQuantity, location);
        filament.describe(material, colorHex, qrCode);
        filament.changePurchasePrice(purchasePricePerUnit);
        return filament;
    }

    @Override
    public void applyTo(ProductionMaterial target) {
        if (!(target instanceof Filament filament)) {
            throw new InvalidOperationException("Ten materiał nie jest filamentem");
        }
        filament.updateDetails(name, minQuantity, location);
        filament.describe(material, colorHex, qrCode);
        if (purchasePricePerUnit != null) {
            filament.changePurchasePrice(purchasePricePerUnit);
        }
    }

    @Override
    public MaterialRequest withoutPurchasePrice() {
        return new FilamentRequest(name, material, colorHex, quantity, minQuantity, location, qrCode, null);
    }
}
