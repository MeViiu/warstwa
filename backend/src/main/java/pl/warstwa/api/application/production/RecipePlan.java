package pl.warstwa.api.application.production;

import pl.warstwa.api.domain.inventory.ProductionMaterial;

/** Ile sztuk da się wyprodukować i który materiał ogranicza produkcję. */
public record RecipePlan(int maxUnits, ProductionMaterial bottleneck) {
}
