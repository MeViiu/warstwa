package pl.warstwa.api.application.purchase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.purchase.Supplier;
import pl.warstwa.api.infrastructure.persistence.PurchaseOrderRepository;
import pl.warstwa.api.infrastructure.persistence.SupplierRepository;

import java.time.Clock;

@Service
public class SupplierService extends SoftDeleteCrudService<Supplier> {

    private final SupplierRepository repository;
    private final PurchaseOrderRepository purchaseOrders;

    public SupplierService(SupplierRepository repository, PurchaseOrderRepository purchaseOrders, Clock clock) {
        super(repository, clock, "Dostawca");
        this.repository = repository;
        this.purchaseOrders = purchaseOrders;
    }

    @Transactional
    public Supplier create(SupplierCommand command) {
        return repository.save(new Supplier(command.name(), command.email(), command.phone(), command.note()));
    }

    @Transactional
    public Supplier update(Long id, SupplierCommand command) {
        Supplier supplier = getActive(id);
        supplier.update(command.name(), command.email(), command.phone(), command.note());
        return supplier;
    }

    @Override
    protected void ensureNotReferenced(Supplier supplier) {
        if (purchaseOrders.existsBySupplierId(supplier.getId())) {
            throw new InvalidOperationException("Dostawca " + supplier.getName()
                    + " ma zamówienia i nie może zostać trwale usunięty");
        }
    }
}
