package pl.warstwa.api.infrastructure.persistence;

import pl.warstwa.api.domain.purchase.PurchaseOrder;
import pl.warstwa.api.domain.purchase.PurchaseOrderStatus;

public interface PurchaseOrderRepository extends SoftDeletableRepository<PurchaseOrder> {

    long countByStatusAndDeletedAtIsNull(PurchaseOrderStatus status);

    boolean existsBySupplierId(Long supplierId);
}
