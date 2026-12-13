package pl.warstwa.api.web.purchase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
import pl.warstwa.api.application.purchase.SupplierCommand;
import pl.warstwa.api.application.purchase.SupplierService;
import pl.warstwa.api.domain.purchase.Supplier;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController extends TrashableController<Supplier, SupplierController.SupplierResponse> {

    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.PURCHASING)
    public List<SupplierResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @PostMapping
    @PreAuthorize(Roles.PURCHASING)
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierResponse create(@Valid @RequestBody SupplierRequest request) {
        return toResponse(service.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.PURCHASING)
    public SupplierResponse update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return toResponse(service.update(id, request.toCommand()));
    }

    @Override
    protected SoftDeleteCrudService<Supplier> service() {
        return service;
    }

    @Override
    protected SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(supplier.getId(), supplier.getName(), supplier.getEmail(), supplier.getPhone(),
                supplier.getNote(), supplier.getDeletedAt());
    }

    public record SupplierRequest(
            @NotBlank @Size(max = 120) String name,
            @Email @Size(max = 160) String email,
            @Size(max = 40) String phone,
            @Size(max = 500) String note) {

        SupplierCommand toCommand() {
            return new SupplierCommand(name, email, phone, note);
        }
    }

    public record SupplierResponse(Long id, String name, String email, String phone, String note, Instant deletedAt) {
    }
}
