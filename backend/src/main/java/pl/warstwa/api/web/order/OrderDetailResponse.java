package pl.warstwa.api.web.order;

import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.order.OrderStatusChange;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Zamówienie z historią statusów: kto, kiedy i na jaki status je przestawił. */
public record OrderDetailResponse(
        Long id,
        String number,
        String customerName,
        String customerEmail,
        OrderStatus status,
        List<OrderResponse.Item> items,
        BigDecimal total,
        String discountCode,
        BigDecimal discountAmount,
        BigDecimal refundedAmount,
        /* Ile jeszcze można zwrócić (zero dla nieopłaconych). */
        BigDecimal refundable,
        /* Język maili do klienta. */
        CustomerLanguage language,
        Instant createdAt,
        List<StatusChange> history) {

    public static OrderDetailResponse from(CustomerOrder order) {
        OrderResponse summary = OrderResponse.from(order);
        return new OrderDetailResponse(summary.id(), summary.number(), summary.customerName(), summary.customerEmail(),
                summary.status(), summary.items(), summary.total(), summary.discountCode(),
                summary.discountAmount(), summary.refundedAmount(), order.refundable(), order.getLanguage(), summary.createdAt(),
                order.getHistory().stream().map(StatusChange::from).toList());
    }

    public record StatusChange(OrderStatus fromStatus, OrderStatus toStatus, String changedBy, Instant changedAt) {

        static StatusChange from(OrderStatusChange change) {
            return new StatusChange(change.getFromStatus(), change.getToStatus(), change.getChangedBy(),
                    change.getCreatedAt());
        }
    }
}
