package pl.warstwa.api.infrastructure.persistence;

import pl.warstwa.api.domain.inventory.Product;

import java.util.Optional;

public interface ProductRepository extends SoftDeletableRepository<Product> {

    boolean existsBySku(String sku);

    Optional<Product> findBySkuAndDeletedAtIsNull(String sku);
}
