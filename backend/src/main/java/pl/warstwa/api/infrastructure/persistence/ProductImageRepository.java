package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pl.warstwa.api.domain.inventory.ProductImage;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    /** Same identyfikatory, bez wczytywania obrazów z bazy. */
    @Query("select new pl.warstwa.api.infrastructure.persistence.ImageRef(i.product.id, i.id) "
            + "from ProductImage i order by i.product.id, i.position, i.id")
    List<ImageRef> findAllRefs();

    @Query("select new pl.warstwa.api.infrastructure.persistence.ImageRef(i.product.id, i.id) "
            + "from ProductImage i where i.product.id = :productId order by i.position, i.id")
    List<ImageRef> findRefsByProductId(Long productId);

    List<ProductImage> findByProductIdOrderByPositionAscIdAsc(Long productId);
}
