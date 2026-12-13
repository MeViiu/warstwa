package pl.warstwa.api.domain.purchase;

import pl.warstwa.api.domain.inventory.InventoryItem;
import pl.warstwa.api.domain.inventory.ProductionMaterial;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Propozycja „co domówić”: materiały poniżej progu, uzupełnione do dwukrotności progu.
 * Dzięki temu po dostawie materiał nie wraca od razu pod próg.
 */
public class ReorderPlanner {

    private static final BigDecimal TARGET_MULTIPLIER = BigDecimal.valueOf(2);

    public List<ReorderSuggestion> suggest(List<? extends ProductionMaterial> materials) {
        return materials.stream()
                .filter(material -> !material.isDeleted())
                .filter(InventoryItem::isLow)
                .map(material -> new ReorderSuggestion(material, suggestedQuantity(material)))
                .sorted(Comparator.comparing(suggestion -> suggestion.material().getName()))
                .toList();
    }

    static BigDecimal suggestedQuantity(ProductionMaterial material) {
        BigDecimal target = material.getMinQuantity().multiply(TARGET_MULTIPLIER);
        return target.subtract(material.getQuantity()).setScale(0, RoundingMode.CEILING);
    }

    public record ReorderSuggestion(ProductionMaterial material, BigDecimal quantity) {
    }
}
