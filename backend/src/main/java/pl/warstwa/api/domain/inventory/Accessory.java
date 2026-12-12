package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import pl.warstwa.api.domain.common.StockUnit;

import java.math.BigDecimal;

/** Akcesoria liczone w sztukach: kółka do breloków, łańcuszki, magnesy, opakowania. */
@Entity
@DiscriminatorValue("ACCESSORY")
public class Accessory extends ProductionMaterial {

    @Column(length = 60)
    private String category;

    protected Accessory() {
    }

    public Accessory(String name, String category, BigDecimal quantity, BigDecimal minQuantity, String location) {
        super(name, quantity, minQuantity, location);
        this.category = category;
    }

    public void changeCategory(String newCategory) {
        category = newCategory;
    }

    @Override
    public StockUnit unit() {
        return StockUnit.PIECE;
    }

    @Override
    public MaterialKind kind() {
        return MaterialKind.ACCESSORY;
    }

    public String getCategory() {
        return category;
    }
}
