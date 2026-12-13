package pl.warstwa.api.application.purchase;

import java.math.BigDecimal;
import java.util.List;

public record PurchaseOrderCommand(Long supplierId, List<Line> lines) {

    public record Line(Long materialId, BigDecimal quantity, BigDecimal unitPrice) {
    }
}
