package pl.warstwa.app.domain;

import java.math.BigDecimal;

/** Materiał z magazynu produkcyjnego: filament (gramy) albo akcesorium (sztuki). */
public final class MaterialItem extends InventoryItem {

    public static final String KIND_FILAMENT = "FILAMENT";
    public static final String KIND_ACCESSORY = "ACCESSORY";

    private final String kind;
    private final String material;
    private final String colorHex;
    private final String category;

    public MaterialItem(long id, String kind, String name, BigDecimal quantity, BigDecimal minQuantity, String unit,
                        boolean low, String location, String material, String colorHex, String category) {
        super(id, name, quantity, minQuantity, unit, low, location);
        this.kind = kind;
        this.material = material;
        this.colorHex = colorHex;
        this.category = category;
    }

    public boolean isFilament() {
        return KIND_FILAMENT.equals(kind);
    }

    @Override
    public Warehouse warehouse() {
        return Warehouse.PRODUCTION;
    }

    @Override
    public String subtitle() {
        return isFilament() ? joinNonBlank(material, getLocation()) : joinNonBlank(category, getLocation());
    }

    @Override
    public int accentColor() {
        return isFilament() ? Colors.parse(colorHex) : Colors.NEUTRAL;
    }

    public String getKind() {
        return kind;
    }

    public String getMaterial() {
        return material;
    }

    public String getColorHex() {
        return colorHex;
    }

    public String getCategory() {
        return category;
    }
}
