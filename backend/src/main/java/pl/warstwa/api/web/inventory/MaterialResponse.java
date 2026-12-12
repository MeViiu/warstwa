package pl.warstwa.api.web.inventory;

import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.MaterialKind;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.time.Instant;

/** Pola specyficzne dla rodzaju (np. kolor filamentu) są puste dla innych rodzajów. */
public record MaterialResponse(
        Long id,
        MaterialKind kind,
        String name,
        BigDecimal quantity,
        BigDecimal minQuantity,
        String unit,
        boolean low,
        String location,
        FilamentMaterial material,
        String colorHex,
        String qrCode,
        String category,
        BigDecimal purchasePricePerUnit,
        Instant deletedAt) {

    public static MaterialResponse from(ProductionMaterial item, boolean includePurchasePrice) {
        Filament filament = item instanceof Filament f ? f : null;
        Accessory accessory = item instanceof Accessory a ? a : null;
        return new MaterialResponse(
                item.getId(),
                item.kind(),
                item.getName(),
                item.getQuantity(),
                item.getMinQuantity(),
                item.unit().symbol(),
                item.isLow(),
                item.getLocation(),
                filament == null ? null : filament.getMaterial(),
                filament == null ? null : filament.getColorHex(),
                filament == null ? null : filament.getQrCode(),
                accessory == null ? null : accessory.getCategory(),
                includePurchasePrice ? item.getPurchasePricePerUnit() : null,
                item.getDeletedAt());
    }
}
