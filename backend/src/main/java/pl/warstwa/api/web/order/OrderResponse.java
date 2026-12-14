package pl.warstwa.api.web.order;

import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderItem;
import pl.warstwa.api.domain.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String number,
        String customerName,
        String customerEmail,
        OrderStatus status,
        List<Item> items,
        BigDecimal total,
        String discountCode,
        BigDecimal discountAmount,
        BigDecimal refundedAmount,
        Instant createdAt,
        Instant deletedAt) {

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(order.getId(), order.getNumber(), order.getCustomerName(), order.getCustomerEmail(),
                order.getStatus(), order.getItems().stream().map(Item::from).toList(), order.total(),
                order.getDiscountCode(), order.getDiscountAmount(),
                order.getRefundedAmount(), order.getCreatedAt(), order.getDeletedAt());
    }

    /** {@code personalization}: napis klienta do wykonania na tej pozycji, null bez personalizacji. */
    public record Item(Long productId, String productName, int quantity, BigDecimal unitPrice, String personalization) {

        static Item from(OrderItem item) {
            return new Item(item.getProduct().getId(), item.getProduct().getName(), item.getQuantity(), item.getUnitPrice(),
                    item.getPersonalization());
        }
    }
}
