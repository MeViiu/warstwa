package pl.warstwa.api.domain.production;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "recipe_items", schema = "produkcja")
public class RecipeItem extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "material_id")
    private ProductionMaterial material;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amountPerUnit;

    protected RecipeItem() {
    }

    RecipeItem(Recipe recipe, ProductionMaterial material, BigDecimal amountPerUnit) {
        if (material == null) {
            throw new InvalidOperationException("Składnik receptury musi wskazywać materiał");
        }
        if (amountPerUnit == null || amountPerUnit.signum() <= 0) {
            throw new InvalidOperationException("Zużycie na sztukę musi być większe od zera");
        }
        this.recipe = recipe;
        this.material = material;
        this.amountPerUnit = amountPerUnit;
    }

    public BigDecimal requiredFor(int units) {
        return amountPerUnit.multiply(BigDecimal.valueOf(units));
    }

    /** Ile sztuk produktu wystarczy z bieżącego stanu tego materiału. Materiał w koszu daje zero. */
    public int maxUnits() {
        if (material.isDeleted()) {
            return 0;
        }
        return material.getQuantity().divide(amountPerUnit, 0, RoundingMode.FLOOR).intValueExact();
    }

    public ProductionMaterial getMaterial() {
        return material;
    }

    public BigDecimal getAmountPerUnit() {
        return amountPerUnit;
    }
}
