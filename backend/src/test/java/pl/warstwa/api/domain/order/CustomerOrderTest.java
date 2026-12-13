package pl.warstwa.api.domain.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pl.warstwa.api.domain.common.InsufficientStockException;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class CustomerOrderTest {

    private Product planter;
    private Product keyring;
    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        planter = new Product("DON", "Doniczka", new BigDecimal("39.00"), new BigDecimal("14"), BigDecimal.ONE, null);
        keyring = new Product("BRL", "Brelok", new BigDecimal("15.00"), new BigDecimal("3"), BigDecimal.ONE, null);
        order = new CustomerOrder("W-2611-0001", " Anna Nowak ", "anna@example.com", "anna");
    }

    @Test
    void addingItemTakesProductFromStock() {
        order.addItem(planter, 2);

        assertThat(planter.getQuantity()).isEqualByComparingTo("12");
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getCustomerName()).isEqualTo("Anna Nowak");
    }

    @Test
    void totalSumsLinesWithPriceAtOrderTime() {
        order.addItem(planter, 2);
        order.addItem(keyring, 1);
        planter.changePrice(new BigDecimal("99.00"));

        assertThat(order.total()).isEqualByComparingTo("93.00");
    }

    @Test
    void cannotOrderMoreThanInStock() {
        assertThatThrownBy(() -> order.addItem(keyring, 4)).isInstanceOf(InsufficientStockException.class);
        assertThat(order.getItems()).isEmpty();
    }

    @Test
    void quantityMustBePositive() {
        assertThatThrownBy(() -> order.addItem(keyring, 0)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void cancellingReturnsItemsToStock() {
        order.addItem(planter, 2);

        order.changeStatus(OrderStatus.CANCELLED, "anna");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(planter.getQuantity()).isEqualByComparingTo("14");
    }

    @Test
    void shippingDoesNotReturnStock() {
        order.addItem(planter, 2);

        order.changeStatus(OrderStatus.PAID, "anna");
        order.changeStatus(OrderStatus.SHIPPED, "anna");

        assertThat(planter.getQuantity()).isEqualByComparingTo("12");
    }

    @Test
    void invalidTransitionIsRejected() {
        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED, "anna"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Nie można zmienić statusu z NEW na SHIPPED");
    }

    @Test
    void itemsCanBeAddedOnlyToNewOrder() {
        order.changeStatus(OrderStatus.PAID, "anna");

        assertThatThrownBy(() -> order.addItem(planter, 1)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void historyRecordsCreationAndEveryChange() {
        order.changeStatus(OrderStatus.PAID, "kasia");
        order.changeStatus(OrderStatus.SHIPPED, "magazyn");

        assertThat(order.getHistory())
                .extracting(OrderStatusChange::getFromStatus, OrderStatusChange::getToStatus, OrderStatusChange::getChangedBy)
                .containsExactly(
                        tuple(null, OrderStatus.NEW, "anna"),
                        tuple(OrderStatus.NEW, OrderStatus.PAID, "kasia"),
                        tuple(OrderStatus.PAID, OrderStatus.SHIPPED, "magazyn"));
    }

    @Test
    void rejectedChangeIsNotRecorded() {
        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED, "kasia"));

        assertThat(order.getHistory()).hasSize(1);
    }

    @Test
    void customerNameIsRequired() {
        assertThatThrownBy(() -> new CustomerOrder("W-1", " ", "a@b.pl", "anna")).isInstanceOf(InvalidOperationException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "NEW, PAID, true",
            "NEW, CANCELLED, true",
            "NEW, SHIPPED, false",
            "PAID, IN_PRODUCTION, true",
            "PAID, SHIPPED, true",
            "PAID, NEW, false",
            "IN_PRODUCTION, SHIPPED, true",
            "IN_PRODUCTION, CANCELLED, true",
            "IN_PRODUCTION, PAID, false",
            "SHIPPED, CANCELLED, false",
            "CANCELLED, NEW, false"
    })
    void statusTransitions(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void onlyCancellationReleasesStock() {
        for (OrderStatus status : OrderStatus.values()) {
            assertThat(status.releasesStock()).isEqualTo(status == OrderStatus.CANCELLED);
        }
    }
}
