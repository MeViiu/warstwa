package pl.warstwa.api.web.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
import pl.warstwa.api.application.order.OrderService;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController extends TrashableController<CustomerOrder, OrderResponse> {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.ORDERS)
    public List<OrderResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.ORDERS)
    public OrderDetailResponse get(@PathVariable Long id) {
        return OrderDetailResponse.from(service.getWithHistory(id));
    }

    @PostMapping
    @PreAuthorize(Roles.ORDERS)
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody OrderRequest request) {
        return toResponse(service.place(request.toCommand(), CurrentUser.username()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Roles.ORDERS)
    public OrderResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return toResponse(service.changeStatus(id, request.status(), CurrentUser.username()));
    }

    @Override
    protected SoftDeleteCrudService<CustomerOrder> service() {
        return service;
    }

    @Override
    protected OrderResponse toResponse(CustomerOrder order) {
        return OrderResponse.from(order);
    }

    public record StatusRequest(@NotNull OrderStatus status) {
    }
}
