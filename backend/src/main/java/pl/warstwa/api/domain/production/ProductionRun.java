package pl.warstwa.api.domain.production;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;

/** Wykonane zlecenie produkcji: kto, z jakiej receptury i ile sztuk. */
@Entity
@Table(name = "production_runs", schema = "produkcja")
public class ProductionRun extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @Column(nullable = false)
    private int units;

    @Column(nullable = false, length = 60)
    private String performedBy;

    protected ProductionRun() {
    }

    public ProductionRun(Recipe recipe, int units, String performedBy) {
        this.recipe = recipe;
        this.units = units;
        this.performedBy = performedBy;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public int getUnits() {
        return units;
    }

    public String getPerformedBy() {
        return performedBy;
    }
}
