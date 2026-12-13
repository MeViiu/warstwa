package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import pl.warstwa.api.domain.production.RecipeItem;

/** Sprawdza, czy materiał lub produkt jest używany, zanim zostanie trwale usunięty. */
public interface UsageRepository extends Repository<RecipeItem, Long> {

    @Query("select count(i) > 0 from RecipeItem i where i.material.id = :materialId")
    boolean isMaterialUsedInRecipe(@Param("materialId") Long materialId);

    @Query("select count(l) > 0 from PurchaseOrderLine l where l.material.id = :materialId")
    boolean isMaterialUsedInPurchaseOrder(@Param("materialId") Long materialId);

    @Query("select count(r) > 0 from Recipe r where r.product.id = :productId")
    boolean isProductUsedInRecipe(@Param("productId") Long productId);

    @Query("select count(i) > 0 from OrderItem i where i.product.id = :productId")
    boolean isProductUsedInOrder(@Param("productId") Long productId);
}
