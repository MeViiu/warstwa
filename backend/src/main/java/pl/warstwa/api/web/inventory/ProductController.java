package pl.warstwa.api.web.inventory;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.inventory.InvalidImageException;
import pl.warstwa.api.application.inventory.ProductImageService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.AmountRequest;
import pl.warstwa.api.web.common.TrashableController;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Magazyn sprzedażowy (gotowe produkty). */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController extends TrashableController<Product, ProductResponse> {

    private final ProductService service;
    private final ProductImageService images;

    public ProductController(ProductService service, ProductImageService images) {
        this.service = service;
        this.images = images;
    }

    @GetMapping
    @PreAuthorize(Roles.STAFF)
    public List<ProductResponse> list() {
        Map<Long, List<Long>> gallery = images.imageIdsByProduct();
        return service.findActive().stream()
                .map(product -> ProductResponse.from(product, gallery.getOrDefault(product.getId(), List.of())))
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.STAFF)
    public ProductResponse get(@PathVariable Long id) {
        return toResponse(service.getActive(id));
    }

    @PostMapping
    @PreAuthorize(Roles.INVENTORY_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return toResponse(service.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return toResponse(service.update(id, request.toCommand()));
    }

    @PostMapping("/{id}/restock")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public ProductResponse restock(@PathVariable Long id, @Valid @RequestBody AmountRequest request) {
        return toResponse(service.restock(id, request.amount()));
    }

    /** Zdjęcie do galerii produktu; serwer sam sprawdza i przetwarza plik. Zwraca nową kolejność zdjęć. */
    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public List<Long> addImage(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        try {
            return images.add(id, file.getBytes());
        } catch (IOException e) {
            throw new InvalidImageException("Nie udało się odebrać pliku");
        }
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public List<Long> removeImage(@PathVariable Long id, @PathVariable Long imageId) {
        return images.remove(id, imageId);
    }

    @PostMapping("/{id}/images/{imageId}/main")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public List<Long> makeMainImage(@PathVariable Long id, @PathVariable Long imageId) {
        return images.makeMain(id, imageId);
    }

    @Override
    protected SoftDeleteCrudService<Product> service() {
        return service;
    }

    @Override
    protected ProductResponse toResponse(Product product) {
        return ProductResponse.from(product, images.imageIds(product.getId()));
    }
}
