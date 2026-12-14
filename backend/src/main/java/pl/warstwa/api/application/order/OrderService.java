package pl.warstwa.api.application.order;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;

import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class OrderService extends SoftDeleteCrudService<CustomerOrder> {

    private static final DateTimeFormatter NUMBER_MONTH =
            DateTimeFormatter.ofPattern("yyMM").withZone(ZoneId.of("Europe/Warsaw"));

    private final OrderRepository repository;
    private final ProductService productService;
    private final CustomerNotifications notifications;
    private final Clock clock;

    public OrderService(OrderRepository repository, ProductService productService,
                        CustomerNotifications notifications, Clock clock) {
        super(repository, clock, "Zamówienie");
        this.repository = repository;
        this.notifications = notifications;
        this.productService = productService;
        this.clock = clock;
    }

    /** Zamówienie z pozycjami i historią statusów (historia ładowana tylko tutaj). */
    @Transactional(readOnly = true)
    public CustomerOrder getWithHistory(Long id) {
        CustomerOrder order = getActive(id);
        // Odwołanie do listy wczytuje historię z bazy, zanim transakcja się zakończy.
        order.getHistory().size();
        return order;
    }

    @Transactional
    public CustomerOrder place(OrderCommand command, String createdBy) {
        if (command.lines() == null || command.lines().isEmpty()) {
            throw new InvalidOperationException("Zamówienie musi mieć co najmniej jedną pozycję");
        }
        CustomerOrder order = new CustomerOrder(nextNumber(), command.customerName(), command.customerEmail(), createdBy);
        order.useLanguage(command.language());
        command.lines().forEach(line ->
                order.addItem(productService.getActive(line.productId()), line.quantity()));
        CustomerOrder saved = repository.save(order);
        notifications.orderPlaced(saved);
        return saved;
    }

    @Transactional
    public CustomerOrder changeStatus(Long id, OrderStatus status, String changedBy) {
        CustomerOrder order = getActive(id);
        order.changeStatus(status, changedBy);
        notifications.orderStatusChanged(order);
        return order;
    }

    private String nextNumber() {
        return "W-%s-%04d".formatted(NUMBER_MONTH.format(clock.instant()), repository.count() + 1);
    }
}
