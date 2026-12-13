package pl.warstwa.api.domain.production;

import pl.warstwa.api.domain.common.InsufficientStockException;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.util.Comparator;

/** Liczy możliwości produkcji i wykonuje zlecenie: odpisuje materiały, przyjmuje gotowe sztuki. */
public class ProductionPlanner {

    public int maxProducible(Recipe recipe) {
        return limitingItem(recipe).maxUnits();
    }

    public ProductionMaterial bottleneck(Recipe recipe) {
        return limitingItem(recipe).getMaterial();
    }

    public void produce(Recipe recipe, int units) {
        if (units <= 0) {
            throw new InvalidOperationException("Liczba sztuk musi być większa od zera");
        }
        RecipeItem limiting = limitingItem(recipe);
        if (limiting.getMaterial().isDeleted()) {
            throw new InvalidOperationException("Materiał " + limiting.getMaterial().getName() + " jest w koszu");
        }
        if (units > limiting.maxUnits()) {
            ProductionMaterial material = limiting.getMaterial();
            throw new InsufficientStockException(material.getName(), limiting.requiredFor(units),
                    material.getQuantity(), material.unit());
        }
        recipe.getItems().forEach(item -> item.getMaterial().consume(item.requiredFor(units)));
        recipe.getProduct().restock(BigDecimal.valueOf(units));
    }

    private static RecipeItem limitingItem(Recipe recipe) {
        return recipe.getItems().stream()
                .min(Comparator.comparingInt(RecipeItem::maxUnits))
                .orElseThrow(() -> new InvalidOperationException("Receptura nie ma składników"));
    }
}
