package pl.warstwa.api.domain.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reguła kwoty zwrotu, zwrot płatności i zwrot zamówienia. */
class RefundTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-06T10:00:00Z"), ZoneOffset.UTC);

    private static Payment paidPayment() {
        Payment payment = new Payment("p-1", PaymentKind.ORDER, "W-2611-0001", new BigDecimal("50.00"),
                "anna@example.com", "SANDBOX");
        payment.markPaid(new BigDecimal("50.00"), CLOCK);
        return payment;
    }

    private static CustomerOrder order() {
        CustomerOrder order = new CustomerOrder("W-2611-0001", "Anna", "anna@example.com", "sklep WWW");
        order.addItem(new Product("DON", "Doniczka", new BigDecimal("25.00"), BigDecimal.TEN, BigDecimal.ONE, null), 2);
        return order;
    }

    @Test
    void ruleAddsRefundToWhatWasAlreadyReturned() {
        assertThat(RefundRule.add(new BigDecimal("50.00"), null, new BigDecimal("20.00"))).isEqualByComparingTo("20.00");
        assertThat(RefundRule.add(new BigDecimal("50.00"), new BigDecimal("20.00"), new BigDecimal("30.00")))
                .isEqualByComparingTo("50.00");
        assertThat(RefundRule.remaining(new BigDecimal("50.00"), new BigDecimal("20.00"))).isEqualByComparingTo("30.00");
        assertThat(RefundRule.remaining(new BigDecimal("50.00"), null)).isEqualByComparingTo("50.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "30.01", "0.001"})
    void ruleRejectsZeroNegativeTooMuchAndFractionsOfGrosz(String amount) {
        assertThatThrownBy(() -> RefundRule.add(new BigDecimal("50.00"), new BigDecimal("20.00"), new BigDecimal(amount)))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void ruleNamesWhatIsLeftAndAcceptsExactRest() {
        assertThatThrownBy(() -> RefundRule.add(new BigDecimal("50.00"), new BigDecimal("20.50"), new BigDecimal("40")))
                .hasMessage("Do zwrotu zostało najwyżej 29,50 zł");
        assertThatThrownBy(() -> RefundRule.add(BigDecimal.TEN, null, null)).hasMessageContaining("większa od zera");
        assertThat(RefundRule.add(new BigDecimal("50.00"), null, new BigDecimal("50.000"))).isEqualByComparingTo("50");
    }

    @Test
    void paymentBecomesRefundedOnlyWhenWholeAmountReturned() {
        Payment payment = paidPayment();
        payment.attachProviderPayment("pi_1");
        payment.attachProviderPayment(" ");

        payment.refund(new BigDecimal("20.00"));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getRefundedAmount()).isEqualByComparingTo("20.00");

        payment.refund(new BigDecimal("30.00"));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getProviderPaymentId()).isEqualTo("pi_1");
        assertThatThrownBy(() -> payment.refund(BigDecimal.ONE)).hasMessageContaining("już w całości");
    }

    @Test
    void unpaidPaymentCannotBeRefunded() {
        Payment payment = new Payment("p-2", PaymentKind.ORDER, "W-1", BigDecimal.TEN, "a@b.pl", "SANDBOX");

        assertThat(payment.getRefundedAmount()).isZero();
        assertThatThrownBy(() -> payment.refund(BigDecimal.ONE)).hasMessage("Zwrócić można tylko opłaconą płatność");
    }

    @Test
    void orderCanBeRefundedOnlyAfterPaymentAndUpToItsTotal() {
        CustomerOrder order = order();
        assertThat(order.refundable()).isZero();
        assertThatThrownBy(() -> order.recordRefund(BigDecimal.ONE)).hasMessageContaining("nie zostało opłacone");

        order.changeStatus(OrderStatus.PAID, "anna");
        order.changeStatus(OrderStatus.SHIPPED, "anna");
        order.recordRefund(new BigDecimal("10.00"));

        assertThat(order.isPaid()).isTrue();
        assertThat(order.getRefundedAmount()).isEqualByComparingTo("10.00");
        assertThat(order.refundable()).isEqualByComparingTo("40.00");
        assertThat(order.canBeCancelled()).isFalse();
    }

    @Test
    void cancellingPaidOrderThroughRefundReturnsStock() {
        CustomerOrder order = order();
        order.changeStatus(OrderStatus.PAID, "anna");
        assertThat(order.canBeCancelled()).isTrue();

        order.cancel("kierownik", "Klient rezygnuje", CLOCK);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getItems().get(0).getProduct().getQuantity()).isEqualByComparingTo("10");
        assertThat(order.refundable()).isEqualByComparingTo("50.00");
    }

    @Test
    void refundNeedsShortReasonAndPositiveAmount() {
        assertThat(new Refund(PaymentKind.ORDER, "W-1", BigDecimal.ONE, "  Rysa  ", RefundMethod.MANUAL, null, false,
                "kierownik").getReason()).isEqualTo("Rysa");
        assertThatThrownBy(() -> Refund.checkedReason(" ")).hasMessage("Podaj powód zwrotu");
        assertThatThrownBy(() -> Refund.checkedReason(null)).hasMessage("Podaj powód zwrotu");
        assertThatThrownBy(() -> Refund.checkedReason("x".repeat(Refund.MAX_REASON + 1)))
                .hasMessageContaining("najwyżej 300");
        assertThat(Refund.checkedReason("x".repeat(Refund.MAX_REASON))).hasSize(Refund.MAX_REASON);
        assertThatThrownBy(() -> new Refund(PaymentKind.ORDER, "W-1", BigDecimal.ZERO, "Rysa", RefundMethod.MANUAL,
                null, false, "kierownik")).isInstanceOf(InvalidOperationException.class);
    }
}
