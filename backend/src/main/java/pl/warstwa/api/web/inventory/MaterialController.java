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
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.domain.inventory.ProductionMaterial;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.AmountRequest;
import pl.warstwa.api.web.common.TrashableController;

import java.util.List;

/** Magazyn produkcyjny. Niedostępny dla sprzedawców i niewidoczny publicznie. */
@RestController
@RequestMapping("/api/v1/materials")
public class MaterialController extends TrashableController<ProductionMaterial, MaterialResponse> {

    private final MaterialService service;

    public MaterialController(MaterialService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.INVENTORY_READ)
    public List<MaterialResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @GetMapping("/low")
    @PreAuthorize(Roles.INVENTORY_READ)
    public List<MaterialResponse> lowStock() {
        return service.findLowStock().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.INVENTORY_READ)
    public MaterialResponse get(@PathVariable Long id) {
        return toResponse(service.getActive(id));
    }

    @PostMapping
    @PreAuthorize(Roles.INVENTORY_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse create(@Valid @RequestBody MaterialRequest request) {
        return toResponse(service.create(allowedFor(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public MaterialResponse update(@PathVariable Long id, @Valid @RequestBody MaterialRequest request) {
        return toResponse(service.update(id, allowedFor(request)));
    }

    @PostMapping("/{id}/restock")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public MaterialResponse restock(@PathVariable Long id, @Valid @RequestBody AmountRequest request) {
        return toResponse(service.restock(id, request.amount()));
    }

    @PostMapping("/{id}/count")
    @PreAuthorize(Roles.INVENTORY_WRITE)
    public MaterialResponse correctAfterCount(@PathVariable Long id, @Valid @RequestBody AmountRequest request) {
        return toResponse(service.correctAfterCount(id, request.amount()));
    }

    @Override
    protected SoftDeleteCrudService<ProductionMaterial> service() {
        return service;
    }

    @Override
    protected MaterialResponse toResponse(ProductionMaterial material) {
        return MaterialResponse.from(material, CurrentUser.seesPurchasePrices());
    }

    private static MaterialRequest allowedFor(MaterialRequest request) {
        return CurrentUser.seesPurchasePrices() ? request : request.withoutPurchasePrice();
    }
}
