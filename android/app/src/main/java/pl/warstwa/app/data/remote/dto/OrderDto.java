package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.domain.OrderStatus;

public record OrderDto(
        long id,
        String number,
        String customerName,
        String customerEmail,
        String status,
        List<Item> items,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal refundedAmount,
        String language,
        String createdAt,
        List<StatusChange> history
) {
    public record Item(
            String productName,
            int quantity,
            BigDecimal unitPrice,
            String personalization
    ) {
        public BigDecimal lineTotal() {
            return unitPrice == null ? BigDecimal.ZERO : unitPrice.multiply(BigDecimal.valueOf(quantity));
        }

        public boolean hasPersonalization() {
            return personalization != null && !personalization.isBlank();
        }
    }

    public record StatusChange(
            String oldStatus,
            String status,
            String changedBy,
            String changedAt
    ) {
        public OrderStatus newStatus() {
            return OrderStatus.fromName(status);
        }
    }

    public OrderStatus orderStatus() {
        return OrderStatus.fromName(status);
    }

    public List<Item> safeItems() {
        return items == null ? Collections.emptyList() : items;
    }

    public List<StatusChange> safeHistory() {
        return history == null ? Collections.emptyList() : history;
    }

    public boolean inEnglish() {
        return "EN".equalsIgnoreCase(language);
    }

    public String itemsSummary() {
        return safeItems().stream()
                .map(item -> item.quantity() + " × " + item.productName()
                        + (item.hasPersonalization() ? " „" + item.personalization() + "”" : ""))
                .collect(Collectors.joining(", "));
    }

    public BigDecimal refundable() {
        BigDecimal paid = paidAmount != null ? paidAmount : (total != null ? total : BigDecimal.ZERO);
        BigDecimal refunded = refundedAmount != null ? refundedAmount : BigDecimal.ZERO;
        BigDecimal left = paid.subtract(refunded);
        return left.signum() > 0 ? left : BigDecimal.ZERO;
    }

    public boolean canRefund() {
        return paidAmount != null && paidAmount.signum() > 0 && refundable().signum() > 0;
    }

    public boolean hasRefunds() {
        return refundedAmount != null && refundedAmount.signum() > 0;
    }
}