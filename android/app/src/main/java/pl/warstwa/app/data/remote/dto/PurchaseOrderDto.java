package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.PurchaseStatus;

public record PurchaseOrderDto(
        long id,
        String number,
        String supplierName,
        String status,
        List<Line> lines,
        BigDecimal total,
        String receivedBy,
        String createdAt
) {
    public record Line(
            String materialName,
            BigDecimal quantity,
            String unit,
            BigDecimal unitPrice,
            BigDecimal inStock
    ) {
    }

    public PurchaseStatus purchaseStatus() {
        return PurchaseStatus.fromName(status);
    }

    public List<Line> safeLines() {
        return lines == null ? Collections.emptyList() : lines;
    }

    public String linesSummary() {
        return safeLines().stream()
                .map(line -> Numbers.formatQuantity(line.quantity()) + " " + line.unit() + " " + line.materialName())
                .collect(Collectors.joining(", "));
    }

    public boolean hasKnownValue() {
        return total != null && total.signum() > 0;
    }
}