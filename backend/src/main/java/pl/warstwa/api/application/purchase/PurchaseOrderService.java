package pl.warstwa.api.application.purchase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.purchase.PurchaseOrder;
import pl.warstwa.api.domain.purchase.PurchaseOrderStatus;
import pl.warstwa.api.domain.purchase.ReorderPlanner;
import pl.warstwa.api.infrastructure.persistence.PurchaseOrderRepository;

import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Zamówienia u dostawców: szkic, wysłanie, przyjęcie dostawy (zwiększa stan) albo anulowanie. */
@Service
public class PurchaseOrderService extends SoftDeleteCrudService<PurchaseOrder> {

    private static final DateTimeFormatter NUMBER_MONTH =
            DateTimeFormatter.ofPattern("yyMM").withZone(ZoneId.of("Europe/Warsaw"));

    private final PurchaseOrderRepository repository;
    private final SupplierService supplierService;
    private final MaterialService materialService;
    private final ReorderPlanner planner;
    private final Clock clock;

    public PurchaseOrderService(PurchaseOrderRepository repository, SupplierService supplierService,
                                MaterialService materialService, ReorderPlanner planner, Clock clock) {
        super(repository, clock, "Zamówienie u dostawcy");
        this.repository = repository;
        this.supplierService = supplierService;
        this.materialService = materialService;
        this.planner = planner;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ReorderPlanner.ReorderSuggestion> suggestions() {
        return planner.suggest(materialService.findActive());
    }

    @Transactional
    public PurchaseOrder createDraft(PurchaseOrderCommand command) {
        if (command.lines() == null || command.lines().isEmpty()) {
            throw new InvalidOperationException("Zamówienie musi mieć co najmniej jedną pozycję");
        }
        PurchaseOrder order = new PurchaseOrder(nextNumber(), supplierService.getActive(command.supplierId()));
        command.lines().forEach(line -> order.addLine(materialService.getActive(line.materialId()),
                line.quantity(), line.unitPrice()));
        return repository.save(order);
    }

    /** Szkic ze wszystkich materiałów poniżej progu, w proponowanych ilościach. */
    @Transactional
    public PurchaseOrder createFromSuggestions(Long supplierId) {
        List<ReorderPlanner.ReorderSuggestion> suggestions = suggestions();
        if (suggestions.isEmpty()) {
            throw new InvalidOperationException("Żaden materiał nie jest poniżej progu, nie ma czego domawiać");
        }
        PurchaseOrder order = new PurchaseOrder(nextNumber(), supplierService.getActive(supplierId));
        suggestions.forEach(suggestion -> order.addLine(suggestion.material(), suggestion.quantity(),
                suggestion.material().getPurchasePricePerUnit()));
        return repository.save(order);
    }

    @Transactional
    public PurchaseOrder changeStatus(Long id, PurchaseOrderStatus next, String changedBy) {
        PurchaseOrder order = getActive(id);
        switch (next) {
            case ORDERED -> order.markOrdered(clock);
            case RECEIVED -> order.receive(clock, changedBy);
            case CANCELLED -> order.cancel();
            case DRAFT -> throw new InvalidOperationException("Nie można wrócić do szkicu");
        }
        return order;
    }

    @Transactional(readOnly = true)
    public long countAwaitingDelivery() {
        return repository.countByStatusAndDeletedAtIsNull(PurchaseOrderStatus.ORDERED);
    }

    private String nextNumber() {
        return "Z-%s-%04d".formatted(NUMBER_MONTH.format(clock.instant()), repository.count() + 1);
    }
}
