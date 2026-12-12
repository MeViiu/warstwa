package pl.warstwa.api.web.publiccatalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.inventory.Availability;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Publiczna dostępność produktów dla sklepu WWW. Bez logowania, tylko magazyn sprzedażowy
 * i tylko pola potrzebne klientowi: żadnych materiałów, lokalizacji ani kosztów.
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {

    private final ProductService productService;

    public PublicCatalogController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products")
    public List<PublicProductResponse> list() {
        return productService.findActive().stream()
                .map(PublicProductResponse::from)
                .toList();
    }

    public record PublicProductResponse(String sku, String name, BigDecimal price, Availability availability,
                                        int inStock, Instant createdAt) {

        static PublicProductResponse from(Product product) {
            return new PublicProductResponse(
                    product.getSku(),
                    product.getName(),
                    product.getPrice(),
                    product.availability(),
                    product.getQuantity().intValue(),
                    product.getCreatedAt());
        }
    }
}