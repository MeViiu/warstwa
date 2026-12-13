package pl.warstwa.api.web.production;

import pl.warstwa.api.application.production.RecipePlan;
import pl.warstwa.api.domain.production.Recipe;
import pl.warstwa.api.domain.production.RecipeItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * @param maxUnits   ile sztuk da się teraz wyprodukować
 * @param bottleneck nazwa materiału, który ogranicza produkcję
 */
public record RecipeResponse(
        Long id,
        Long productId,
        String productName,
        List<Item> items,
        int maxUnits,
        String bottleneck,
        Instant deletedAt) {

    public static RecipeResponse from(Recipe recipe, RecipePlan plan) {
        return new RecipeResponse(
                recipe.getId(),
                recipe.getProduct().getId(),
                recipe.getProduct().getName(),
                recipe.getItems().stream().map(Item::from).toList(),
                plan.maxUnits(),
                plan.bottleneck().getName(),
                recipe.getDeletedAt());
    }

    public record Item(Long materialId, String materialName, BigDecimal amountPerUnit, String unit,
                       BigDecimal inStock, int enoughForUnits) {

        static Item from(RecipeItem item) {
            return new Item(item.getMaterial().getId(), item.getMaterial().getName(), item.getAmountPerUnit(),
                    item.getMaterial().unit().symbol(), item.getMaterial().getQuantity(), item.maxUnits());
        }
    }
}
