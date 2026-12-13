package pl.warstwa.api.web.purchase;

import pl.warstwa.api.domain.purchase.PurchaseOrder;
import pl.warstwa.api.domain.purchase.PurchaseOrderLine;
import pl.warstwa.api.domain.purchase.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Ceny zakupu (pozycje i suma) widzi tylko kierownictwo; dla innych ról są puste. */
public record PurchaseOrderResponse(
        Long id,
        String number,
        Long supplierId,
        String supplierName,
        String supplierEmail,
        PurchaseOrderStatus status,
        List<Line> lines,
        BigDecimal total,
        Instant createdAt,
        Instant orderedAt,
        Instant receivedAt,
        String receivedBy) {

    public static PurchaseOrderResponse from(PurchaseOrder order, boolean includePrices) {
        return new PurchaseOrderResponse(order.getId(), order.getNumber(), order.getSupplier().getId(),
                order.getSupplier().getName(), order.getSupplier().getEmail(), order.getStatus(),
                order.getLines().stream().map(line -> Line.from(line, includePrices)).toList(),
                includePrices ? order.total() : null,
                order.getCreatedAt(), order.getOrderedAt(), order.getReceivedAt(), order.getReceivedBy());
    }

    public record Line(Long materialId, String materialName, BigDecimal quantity, String unit, BigDecimal unitPrice,
                       BigDecimal inStock) {

        static Line from(PurchaseOrderLine line, boolean includePrices) {
            return new Line(line.getMaterial().getId(), line.getMaterial().getName(), line.getQuantity(),
                    line.getMaterial().unit().symbol(), includePrices ? line.getUnitPrice() : null,
                    line.getMaterial().getQuantity());
        }
    }
}
