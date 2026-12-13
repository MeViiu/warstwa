package pl.warstwa.api.domain.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import pl.warstwa.api.domain.common.BaseEntity;

/**
 * Zdjęcie produktu. Przechowywane są wyłącznie obrazy przetworzone przez serwer
 * (ponownie zakodowany JPEG bez metadanych), nigdy pliki w postaci przysłanej przez użytkownika.
 */
@Entity
@Table(name = "product_images", schema = "sprzedaz")
public class ProductImage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Product product;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] large;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] thumbnail;

    protected ProductImage() {
    }

    public ProductImage(Product product, int position, byte[] large, byte[] thumbnail) {
        this.product = product;
        this.position = position;
        this.large = large.clone();
        this.thumbnail = thumbnail.clone();
    }

    public Product getProduct() {
        return product;
    }

    public int getPosition() {
        return position;
    }

    public void moveTo(int newPosition) {
        position = newPosition;
    }

    public byte[] getLarge() {
        return large.clone();
    }

    public byte[] getThumbnail() {
        return thumbnail.clone();
    }
}
