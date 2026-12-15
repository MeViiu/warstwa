package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Gotowy produkt z magazynu sprzedażowego. */
public final class ProductItem extends InventoryItem {

    static final int COLOR_IN_STOCK = 0xFF1D8A52;
    static final int COLOR_LOW_STOCK = 0xFFB7791F;
    static final int COLOR_MADE_TO_ORDER = 0xFF2B4BD8;

    private final String sku;
    private final String nameEn;
    private final BigDecimal price;
    private final String availability;
    private final ProductListing listing;
    private final ProductPersonalization personalization;
    private final List<Long> imageIds;

    public ProductItem(long id, String sku, String name, String nameEn, BigDecimal price, BigDecimal quantity,
                       BigDecimal minQuantity, boolean low, String availability, String location,
                       ProductListing listing, ProductPersonalization personalization, List<Long> imageIds) {
        super(id, name, quantity, minQuantity, "szt.", low, location);
        this.sku = sku;
        this.nameEn = nameEn;
        this.price = price;
        this.availability = availability;
        this.listing = listing;
        this.personalization = personalization;
        this.imageIds = Collections.unmodifiableList(new ArrayList<>(imageIds));
    }

    @Override
    public Warehouse warehouse() {
        return Warehouse.SALES;
    }

    @Override
    public String subtitle() {
        return joinNonBlank(sku, Numbers.formatMoney(price) + " zł", availabilityLabel(),
                personalization.enabled() ? "z napisem" : "", photosLabel());
    }

    @Override
    public int accentColor() {
        return switch (availability == null ? "" : availability) {
            case "IN_STOCK" -> COLOR_IN_STOCK;
            case "LOW_STOCK" -> COLOR_LOW_STOCK;
            case "MADE_TO_ORDER" -> COLOR_MADE_TO_ORDER;
            default -> Colors.NEUTRAL;
        };
    }

    String availabilityLabel() {
        return switch (availability == null ? "" : availability) {
            case "IN_STOCK" -> "dostępny";
            case "LOW_STOCK" -> "ostatnie sztuki";
            case "MADE_TO_ORDER" -> "na zamówienie";
            default -> "";
        };
    }

    /** Bez zdjęcia produkt w sklepie wygląda gorzej, więc lista o tym przypomina. */
    String photosLabel() {
        return imageIds.isEmpty() ? "bez zdjęć" : imageIds.size() + " zdj.";
    }

    public ProductListing getListing() {
        return listing;
    }

    public ProductPersonalization getPersonalization() {
        return personalization;
    }

    public List<Long> getImageIds() {
        return imageIds;
    }

    public String getSku() {
        return sku;
    }

    public String getNameEn() {
        return nameEn;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
