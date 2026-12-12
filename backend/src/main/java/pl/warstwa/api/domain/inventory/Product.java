package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.StockUnit;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;

/** Gotowy produkt w magazynie sprzedażowym (schemat "sprzedaz"). */
@Entity
@Table(name = "products", schema = "sprzedaz")
public class Product extends InventoryItem implements Sellable {

    @Column(nullable = false, unique = true, length = 40)
    private String sku;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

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
}