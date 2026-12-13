package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.StockUnit;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;

/** Gotowy produkt w magazynie sprzedażowym (schemat "sprzedaz"). */
@Entity
@Table(name = "products", schema = "sprzedaz")
public class Product extends InventoryItem implements Sellable {

    public static final int MAX_DESCRIPTION = 2000;
    public static final int DEFAULT_LEAD_TIME_DAYS = 3;
    public static final int MAX_LEAD_TIME_DAYS = 60;

    @Column(nullable = false, unique = true, length = 40)
    private String sku;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Nazwa w angielskiej wersji sklepu; gdy pusta, sklep pokazuje nazwę polską. */
    @Column(length = 120)
    private String nameEn;

    /* Pola sklepu WWW. Kolumny dopuszczają NULL, żeby baza sprzed ich dodania aktualizowała się bez migracji;
       gettery zwracają wtedy wartości domyślne. */

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductCategory category;

    @Column(length = MAX_DESCRIPTION)
    private String description;

    @Column(length = MAX_DESCRIPTION)
    private String descriptionEn;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private FilamentMaterial material;

    @Column(length = 40)
    private String color;

    private Boolean featured;

    private Integer leadTimeDays;

    protected Product() {
    }

    public Product(String sku, String name, BigDecimal price, BigDecimal quantity, BigDecimal minQuantity, String location) {
        super(name, quantity, minQuantity, location);
        changeSku(sku);
        changePrice(price);
    }

    public final void changeSku(String newSku) {
        if (newSku == null || newSku.isBlank()) {
            throw new InvalidOperationException("SKU jest wymagane");
        }
        sku = newSku.trim().toUpperCase();
    }

    public final void changePrice(BigDecimal newPrice) {
        if (newPrice == null || newPrice.signum() <= 0) {
            throw new InvalidOperationException("Cena musi być większa od zera");
        }
        price = newPrice;
    }

    public void changeEnglishName(String newNameEn) {
        nameEn = newNameEn == null || newNameEn.isBlank() ? null : newNameEn.trim();
    }

    /** Opis produktu w sklepie: kategoria, teksty PL/EN, wygląd, wyróżnienie i czas wykonania na zamówienie. */
    public void changeShopListing(ShopListing listing) {
        ShopListing effective = listing == null ? ShopListing.defaults() : listing;
        if (effective.leadTimeDays() < 1 || effective.leadTimeDays() > MAX_LEAD_TIME_DAYS) {
            throw new InvalidOperationException("Czas wykonania musi wynosić od 1 do " + MAX_LEAD_TIME_DAYS + " dni");
        }
        category = effective.category() == null ? ProductCategory.OTHER : effective.category();
        description = blankToNull(effective.description());
        descriptionEn = blankToNull(effective.descriptionEn());
        material = effective.material();
        color = blankToNull(effective.color());
        featured = effective.featured();
        leadTimeDays = effective.leadTimeDays();
    }

    public ShopListing shopListing() {
        return new ShopListing(getCategory(), description, descriptionEn, material, color, isFeatured(), getLeadTimeDays());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    public Availability availability() {
        if (getQuantity().signum() == 0) {
            return Availability.MADE_TO_ORDER;
        }
        return isLow() ? Availability.LOW_STOCK : Availability.IN_STOCK;
    }

    @Override
    public StockUnit unit() {
        return StockUnit.PIECE;
    }

    @Override
    public Warehouse warehouse() {
        return Warehouse.SALES;
    }

    @Override
    public String getSku() {
        return sku;
    }

    @Override
    public BigDecimal getPrice() {
        return price;
    }

    public String getNameEn() {
        return nameEn;
    }

    public ProductCategory getCategory() {
        return category == null ? ProductCategory.OTHER : category;
    }

    public boolean isFeatured() {
        return Boolean.TRUE.equals(featured);
    }

    public int getLeadTimeDays() {
        return leadTimeDays == null ? DEFAULT_LEAD_TIME_DAYS : leadTimeDays;
    }
}
