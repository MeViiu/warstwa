package pl.warstwa.api.application.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.InventoryItem;
import pl.warstwa.api.domain.inventory.ProductionMaterial;
import pl.warstwa.api.infrastructure.persistence.MaterialRepository;
import pl.warstwa.api.infrastructure.persistence.UsageRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

/** Magazyn produkcyjny: filamenty i akcesoria. */
@Service
public class MaterialService extends SoftDeleteCrudService<ProductionMaterial> {

    private final MaterialRepository repository;
    private final UsageRepository usage;

    public MaterialService(MaterialRepository repository, UsageRepository usage, Clock clock) {
        super(repository, clock, "Materiał");
        this.repository = repository;
        this.usage = usage;
    }

    @Override
    protected void ensureNotReferenced(ProductionMaterial material) {
        if (usage.isMaterialUsedInRecipe(material.getId())) {
            throw new InvalidOperationException("Materiał " + material.getName()
                    + " jest używany w recepturze. Najpierw usuń go z receptury.");
        }
        if (usage.isMaterialUsedInPurchaseOrder(material.getId())) {
            throw new InvalidOperationException("Materiał " + material.getName()
                    + " występuje w zamówieniu u dostawcy i nie może zostać trwale usunięty");
        }
    }

    @Transactional
    public ProductionMaterial create(MaterialDraft draft) {
        return repository.save(draft.create());
    }

    @Transactional
    public ProductionMaterial update(Long id, MaterialDraft draft) {
        ProductionMaterial material = getActive(id);
        draft.applyTo(material);
        return material;
    }

    @Transactional
    public ProductionMaterial restock(Long id, BigDecimal amount) {
        ProductionMaterial material = getActive(id);
        material.restock(amount);
        return material;
    }

    @Transactional
    public ProductionMaterial correctAfterCount(Long id, BigDecimal countedQuantity) {
        ProductionMaterial material = getActive(id);
        material.correctQuantity(countedQuantity);
        return material;
    }

    @Transactional(readOnly = true)
    public List<ProductionMaterial> findLowStock() {
        return findActive().stream().filter(InventoryItem::isLow).toList();
    }
}
