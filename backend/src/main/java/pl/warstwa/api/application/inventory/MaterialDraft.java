package pl.warstwa.api.application.inventory;

import pl.warstwa.api.domain.inventory.ProductionMaterial;

/** Dane nowego lub edytowanego materiału. Każdy rodzaj materiału sam wie, jak się utworzyć i zaktualizować. */
public interface MaterialDraft {

    ProductionMaterial create();

    void applyTo(ProductionMaterial material);
}
