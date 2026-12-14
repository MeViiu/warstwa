package pl.warstwa.api.application.order;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.application.discount.AppliedDiscount;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.discount.DiscountRejectedException;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-03T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private OrderRepository repository;
    @Mock
    private ProductService products;
    @Mock
    private DiscountService discounts;
    @Mock
    private CustomerNotifications notifications;

    private OrderService service() {
        return new OrderService(repository, products, discounts, notifications, CLOCK);
    }

    @Test
    void numberContainsMonthAndSequence() {
        Product planter = new Product("DON", "Doniczka", new BigDecimal("39"), new BigDecimal("5"), BigDecimal.ONE, null);
        when(products.getActive(3L)).thenReturn(planter);
        when(repository.count()).thenReturn(41L);
        when(repository.save(any(CustomerOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerOrder order = service().place(new OrderCommand("Anna", "anna@example.com",
                List.of(new OrderCommand.Line(3L, 2)), null, null), "anna");

        assertThat(order.getNumber()).isEqualTo("W-2611-0042");
        assertThat(order.total()).isEqualByComparingTo("78");
        assertThat(planter.getQuantity()).isEqualByComparingTo("3");
    }

    @Test
    void orderNeedsAtLeastOneLine() {
        assertThatThrownBy(() -> service().place(new OrderCommand("Anna", "a@b.pl", List.of(), null, null), "anna"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Zamówienie musi mieć co najmniej jedną pozycję");
        assertThatThrownBy(() -> service().place(new OrderCommand("Anna", "a@b.pl", null, null, null), "anna"))
                .isInstanceOf(InvalidOperationException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void changeStatusDelegatesToOrder() {
        CustomerOrder order = new CustomerOrder("W-1", "Anna", "a@b.pl", "anna");
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(order));

        service().changeStatus(1L, OrderStatus.PAID, "kasia");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getHistory()).hasSize(2);
    }

    @Test
    void detailsIncludeStatusHistory() {
        CustomerOrder order = new CustomerOrder("W-1", "Anna", "a@b.pl", "anna");
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(order));

        assertThat(service().getWithHistory(1L).getHistory()).hasSize(1);
    }

    @Test
    void discountCodeIsRedeemedAgainstGoodsValueAndAppliedToOrder() {
        Product planter = new Product("DON", "Doniczka", new BigDecimal("39"), new BigDecimal("5"), BigDecimal.ONE, null);
        when(products.getActive(3L)).thenReturn(planter);
        when(discounts.redeem("JESIEN", DiscountScope.SHOP, new BigDecimal("78")))
                .thenReturn(Optional.of(new AppliedDiscount("JESIEN", new BigDecimal("7.80"))));
        when(repository.save(any(CustomerOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerOrder order = service().place(new OrderCommand("Anna", "anna@example.com",
                List.of(new OrderCommand.Line(3L, 2)), "JESIEN", null), "anna");

        assertThat(order.getDiscountCode()).isEqualTo("JESIEN");
        assertThat(order.total()).isEqualByComparingTo("70.20");
    }

    @Test
    void rejectedDiscountLeavesStockUntouched() {
        Product planter = new Product("DON", "Doniczka", new BigDecimal("39"), new BigDecimal("5"), BigDecimal.ONE, null);
        when(products.getActive(3L)).thenReturn(planter);
        when(discounts.redeem(any(), any(), any())).thenThrow(new DiscountRejectedException("Kod wygasł"));

        assertThatThrownBy(() -> service().place(new OrderCommand("Anna", "anna@example.com",
                List.of(new OrderCommand.Line(3L, 2)), "STARY", null), "anna"))
                .isInstanceOf(DiscountRejectedException.class);
        assertThat(planter.getQuantity()).isEqualByComparingTo("5");
    }

    @Test
    void cancellingOrderGivesDiscountUseBack() {
        CustomerOrder order = new CustomerOrder("W-1", "Anna", "a@b.pl", "anna");
        order.addItem(new Product("DON", "Doniczka", new BigDecimal("39"), new BigDecimal("5"), BigDecimal.ONE, null), 1);
        order.applyDiscount("JESIEN", new BigDecimal("3"));
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(order));

        service().changeStatus(1L, OrderStatus.CANCELLED, "anna");

        verify(discounts).release("JESIEN");
    }
}
