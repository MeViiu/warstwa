package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Pozycja na liście magazynu. Lista pokazuje materiały i produkty tym samym kodem,
 * a każda podklasa sama decyduje o opisie i kolorze.
 */
public abstract class InventoryItem {

    private final long id;
    private final String name;
    private final BigDecimal quantity;
    private final BigDecimal minQuantity;
    private final String unit;
    private final boolean low;
    private final String location;

    protected InventoryItem(long id, String name, BigDecimal quantity, BigDecimal minQuantity, String unit,
                            boolean low, String location) {
        this.id = id;
        this.name = name;
        this.quantity = quantity;
        this.minQuantity = minQuantity;
        this.unit = unit;
        this.low = low;
        this.location = location;
    }

    public abstract Warehouse warehouse();

    public abstract String subtitle();

    public abstract int accentColor();

    public String formattedQuantity() {
        return Numbers.formatQuantity(quantity) + " " + unit;
    }

    protected static String joinNonBlank(String... parts) {
        return Arrays.stream(parts)
                .filter(part -> part != null && !part.trim().isEmpty())
                .collect(Collectors.joining(" · "));
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getMinQuantity() {
        return minQuantity;
    }

    public String getUnit() {
        return unit;
    }

    public boolean isLow() {
        return low;
    }

    public String getLocation() {
        return location;
    }
}
