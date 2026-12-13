package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import pl.warstwa.api.domain.common.InsufficientStockException;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.domain.common.StockUnit;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;

/**
 * Pozycja magazynowa. Każdy typ sam określa jednostkę i magazyn, do którego należy,
 * a reguły stanu (próg, pobranie, przyjęcie) są wspólne.
 */
@MappedSuperclass
public abstract class InventoryItem extends SoftDeletableEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal minQuantity = BigDecimal.ZERO;

    @Column(length = 60)
    private String location;

    protected InventoryItem() {
    }

    protected InventoryItem(String name, BigDecimal quantity, BigDecimal minQuantity, String location) {
        updateDetails(name, minQuantity, location);
        correctQuantity(quantity);
    }

    public abstract StockUnit unit();

    public abstract Warehouse warehouse();

    public boolean isLow() {
        return quantity.compareTo(minQuantity) < 0;
    }

    public void consume(BigDecimal amount) {
        requirePositiveAmount(amount);
        if (quantity.compareTo(amount) < 0) {
            throw new InsufficientStockException(name, amount, quantity, unit());
        }
        quantity = quantity.subtract(amount);
    }

    public void restock(BigDecimal amount) {
        requirePositiveAmount(amount);
        quantity = quantity.add(amount);
    }

    /** Korekta po inwentaryzacji: ustawia stan na policzoną wartość. */
    public void correctQuantity(BigDecimal countedQuantity) {
        requireNonNegative(countedQuantity, "Stan");
        requireWholeNumberIfNeeded(countedQuantity);
        quantity = countedQuantity;
    }

    public final void updateDetails(String newName, BigDecimal newMinQuantity, String newLocation) {
        if (newName == null || newName.isBlank()) {
            throw new InvalidOperationException("Nazwa nie może być pusta");
        }
        requireNonNegative(newMinQuantity, "Próg minimalny");
        name = newName.trim();
        minQuantity = newMinQuantity;
        location = newLocation;
    }

    private void requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidOperationException("Ilość musi być większa od zera");
        }
        requireWholeNumberIfNeeded(amount);
    }

    private void requireWholeNumberIfNeeded(BigDecimal amount) {
        if (!unit().allowsFractions() && amount.stripTrailingZeros().scale() > 0) {
            throw new InvalidOperationException("Ilość w jednostce " + unit().symbol() + " musi być liczbą całkowitą");
        }
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new InvalidOperationException(label + " nie może być ujemny");
        }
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

    public String getLocation() {
        return location;
    }
}
