package pl.warstwa.api.web.publiccatalog;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.inventory.ProductImageService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.inventory.Availability;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Publiczna dostępność produktów i ich zdjęcia dla sklepu WWW. Bez logowania, tylko magazyn sprzedażowy
 * i tylko pola potrzebne klientowi: żadnych materiałów, lokalizacji ani kosztów.
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {

    /** Zdjęcia w bazie nie są nadpisywane (zmiana = nowy rekord), więc przeglądarka może je trzymać długo. */
    private static final CacheControl IMAGE_CACHE = CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable();

    private final ProductService productService;
    private final ProductImageService images;

    public PublicCatalogController(ProductService productService, ProductImageService images) {
        this.productService = productService;
        this.images = images;
    }

    @GetMapping("/products")
    public List<PublicProductResponse> list() {
        Map<Long, List<Long>> gallery = images.imageIdsByProduct();
        return productService.findActive().stream()
                .map(product -> PublicProductResponse.from(product, gallery.getOrDefault(product.getId(), List.of())))
                .toList();
    }

    /** Zdjęcie produktu jako JPEG: duże domyślnie, miniatura przy {@code ?size=thumb}. */
    @GetMapping(value = "/images/{id}", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> image(@PathVariable Long id,
                                        @RequestParam(defaultValue = "large") String size) {
        byte[] bytes = images.publicImage(id, "thumb".equalsIgnoreCase(size));
        return ResponseEntity.ok()
                .cacheControl(IMAGE_CACHE)
                .contentType(MediaType.IMAGE_JPEG)
                .body(bytes);
    }

    public record PublicProductResponse(String sku, String name, String nameEn, BigDecimal price, Availability availability,
                                        int inStock, ProductCategory category, String description, String descriptionEn,
                                        FilamentMaterial material, String color, boolean featured, int leadTimeDays,
                                        List<Long> imageIds, Instant createdAt, PublicPersonalization personalization) {

        static PublicProductResponse from(Product product, List<Long> imageIds) {
            ShopListing listing = product.shopListing();
            Personalization option = product.personalization();
            return new PublicProductResponse(
                    product.getSku(),
                    product.getName(),
                    product.getNameEn(),
                    product.getPrice(),
                    product.availability(),
                    product.getQuantity().intValue(),
                    listing.category(),
                    listing.description(),
                    listing.descriptionEn(),
                    listing.material(),
                    listing.color(),
                    listing.featured(),
                    listing.leadTimeDays(),
                    imageIds,
                    product.getCreatedAt(),
                    option.enabled() ? PublicPersonalization.from(option) : null);
        }
    }

    /** Personalizacja produktu w sklepie; brak (null), gdy produktu nie da się spersonalizować. */
    public record PublicPersonalization(String label, String labelEn, int maxLength, boolean required,
                                        BigDecimal surcharge) {

        static PublicPersonalization from(Personalization option) {
            return new PublicPersonalization(option.label(), option.labelEn(), option.maxLength(), option.required(),
                    option.surcharge());
        }
    }
}
