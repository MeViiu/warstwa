package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;

/** Pozycja magazynu produkcyjnego (schemat "produkcja", niewidoczny dla sklepu). */
@Entity
@Table(name = "materials", schema = "produkcja")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "kind", length = 20)
public abstract class ProductionMaterial extends InventoryItem implements Consumable {

    @Column(precision = 10, scale = 4)
    private BigDecimal purchasePricePerUnit;

    protected ProductionMaterial() {
    }

    protected ProductionMaterial(String name, BigDecimal quantity, BigDecimal minQuantity, String location) {
        super(name, quantity, minQuantity, location);
    }

    public abstract MaterialKind kind();

    @Override
    public final Warehouse warehouse() {
        return Warehouse.PRODUCTION;
    }

    public void changePurchasePrice(BigDecimal pricePerUnit) {
        if (pricePerUnit != null && pricePerUnit.signum() < 0) {
            throw new InvalidOperationException("Cena zakupu nie może być ujemna");
        }
        purchasePricePerUnit = pricePerUnit;
    }

    public BigDecimal getPurchasePricePerUnit() {
        return purchasePricePerUnit;
    }
}
