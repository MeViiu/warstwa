package pl.warstwa.api.web.inventory;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.AmountRequest;
import pl.warstwa.api.web.common.TrashableController;

import java.util.List;

/** Magazyn sprzedażowy (gotowe produkty). */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController extends TrashableController<Product, ProductResponse> {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.STAFF)
    public List<ProductResponse> list() {
        return service.findActive().stream()
                .map(this::toResponse)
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

    @Override
    protected SoftDeleteCrudService<Product> service() {
        return service;
    }

    @Override
    protected ProductResponse toResponse(Product product) {
        return ProductResponse.from(product);
    }
}