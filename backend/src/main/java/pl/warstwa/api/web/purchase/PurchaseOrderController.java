package pl.warstwa.api.web.purchase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.purchase.PurchaseOrderCommand;
import pl.warstwa.api.application.purchase.PurchaseOrderService;
import pl.warstwa.api.domain.purchase.PurchaseOrder;
import pl.warstwa.api.domain.purchase.PurchaseOrderStatus;
import pl.warstwa.api.domain.purchase.ReorderPlanner;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.math.BigDecimal;
import java.util.List;

/** Zamówienia materiałów u dostawców. Przyjęcie dostawy zwiększa stan magazynu produkcyjnego. */
@RestController
@RequestMapping("/api/v1/purchase-orders")
public class PurchaseOrderController extends TrashableController<PurchaseOrder, PurchaseOrderResponse> {

    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.PURCHASING)
    public List<PurchaseOrderResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.PURCHASING)
    public PurchaseOrderResponse get(@PathVariable Long id) {
        return toResponse(service.getActive(id));
    }

    /** Co domówić: materiały poniżej progu z proponowaną ilością (do dwukrotności progu). */
    @GetMapping("/suggestions")
    @PreAuthorize(Roles.PURCHASING)
    public List<SuggestionResponse> suggestions() {
        return service.suggestions().stream().map(SuggestionResponse::from).toList();
    }

    @PostMapping
    @PreAuthorize(Roles.PURCHASING)
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse create(@Valid @RequestBody PurchaseOrderRequest request) {
        return toResponse(service.createDraft(request.toCommand()));
    }

    @PostMapping("/from-suggestions")
    @PreAuthorize(Roles.PURCHASING)
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse createFromSuggestions(@Valid @RequestBody FromSuggestionsRequest request) {
        return toResponse(service.createFromSuggestions(request.supplierId()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Roles.PURCHASING)
    public PurchaseOrderResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return toResponse(service.changeStatus(id, request.status(), CurrentUser.username()));
    }

    @Override
    protected SoftDeleteCrudService<PurchaseOrder> service() {
        return service;
    }

    @Override
    protected PurchaseOrderResponse toResponse(PurchaseOrder order) {
        return PurchaseOrderResponse.from(order, CurrentUser.seesPurchasePrices());
    }

    public record PurchaseOrderRequest(@NotNull Long supplierId, @NotEmpty List<@Valid Line> lines) {

        PurchaseOrderCommand toCommand() {
            return new PurchaseOrderCommand(supplierId, lines.stream()
                    .map(line -> new PurchaseOrderCommand.Line(line.materialId(), line.quantity(), line.unitPrice()))
                    .toList());
        }

        public record Line(@NotNull Long materialId, @NotNull @Positive BigDecimal quantity,
                           @PositiveOrZero BigDecimal unitPrice) {
        }
    }

    public record FromSuggestionsRequest(@NotNull Long supplierId) {
    }

    public record StatusRequest(@NotNull PurchaseOrderStatus status) {
    }

    public record SuggestionResponse(Long materialId, String materialName, BigDecimal inStock, BigDecimal minQuantity,
                                     BigDecimal suggestedQuantity, String unit) {

        static SuggestionResponse from(ReorderPlanner.ReorderSuggestion suggestion) {
            var material = suggestion.material();
            return new SuggestionResponse(material.getId(), material.getName(), material.getQuantity(),
                    material.getMinQuantity(), suggestion.quantity(), material.unit().symbol());
        }
    }
}
