package pl.warstwa.shop.web;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.ImageNotFoundException;

import java.time.Duration;

/**
 * Zdjęcia produktów pod adresem sklepu. Przeglądarka nie łączy się z serwerem Warstwa,
 * więc polityka CSP może zostać przy „tylko własna domena”.
 */
@Controller
public class ProductImageController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable();

    private final CatalogClient catalog;

    public ProductImageController(CatalogClient catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/img/products/{id:\\d{1,18}}.jpg")
    public ResponseEntity<byte[]> large(@PathVariable long id) {
        return image(id, false);
    }

    @GetMapping("/img/products/{id:\\d{1,18}}-thumb.jpg")
    public ResponseEntity<byte[]> thumbnail(@PathVariable long id) {
        return image(id, true);
    }

    private ResponseEntity<byte[]> image(long id, boolean thumbnail) {
        byte[] bytes = catalog.image(id, thumbnail).orElseThrow(ImageNotFoundException::new);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CACHE).body(bytes);
    }
}
