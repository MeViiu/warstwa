package pl.warstwa.api.application.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;
import pl.warstwa.api.domain.payment.Refund;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PaymentRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.persistence.RefundRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Zwroty bez bazy danych i bez operatora płatności (atrapy). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RefundServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);

    private static CustomerOrder order(String number) {
        CustomerOrder order = new CustomerOrder(number, "Anna Nowak", "anna@example.com", "sklep");
        order.addItem(new Product("BRL-1", "Brelok", new BigDecimal("23.00"), BigDecimal.TEN, BigDecimal.ONE, null), 2);
        return order;
    }


    @Mock
    private OrderRepository orders;
    @Mock
    private PrintRequestRepository printRequests;
    @Mock
    private PaymentRepository payments;
    @Mock
    private RefundRepository refunds;
    @Mock
    private PaymentGateway gateway;
    @Mock
    private DiscountService discounts;
    @Mock
    private CustomerNotifications notifications;
    private RefundService service;
    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        service = new RefundService(orders, printRequests, payments, refunds, gateway, discounts, notifications, CLOCK);
        when(refunds.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(gateway.name()).thenReturn("STRIPE");
        order = order("W-5");
        order.changeStatus(OrderStatus.PAID, "x");
        when(orders.findForUpdateByIdAndDeletedAtIsNull(5L)).thenReturn(Optional.of(order));
    }

    @Test
    void onlinePaymentIsRefundedThroughTheOperator() {
        Payment payment = new Payment("p-5", PaymentKind.ORDER, "W-5", order.total(), "a@example.com", "STRIPE");
        payment.markPaid(order.total(), CLOCK);
        when(payments.findFirstByKindAndReferenceAndStatusOrderByIdDesc(PaymentKind.ORDER, "W-5", PaymentStatus.PAID))
                .thenReturn(Optional.of(payment));
        when(gateway.refund(eq(payment), any(), anyString())).thenReturn("re_1");

        Refund refund = service.refundOrder(5L, new RefundCommand(new BigDecimal("10.00"), "Pęknięty", false), "kierownik");

        assertThat(refund.getMethod()).isEqualTo(RefundMethod.ONLINE);
        assertThat(refund.getAmount()).isEqualByComparingTo("10.00");
        assertThat(order.getRefundedAmount()).isEqualByComparingTo("10.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(notifications).refunded(order, refund);
        verify(discounts, never()).release(any());
    }

    @Test
    void manualPaymentRefundsEverythingAndCanCancel() {
        Refund refund = service.refundOrder(5L, new RefundCommand(null, "Klient zrezygnował", true), "wlasciciel");

        assertThat(refund.getMethod()).isEqualTo(RefundMethod.MANUAL);
        assertThat(refund.getAmount()).isEqualByComparingTo("46.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(discounts).release(null);
        verify(gateway, never()).refund(any(), any(), anyString());
    }

    @Test
    void refundFromAnotherOperatorOrOnShippedOrderIsRefused() {
        Payment payment = new Payment("p-5", PaymentKind.ORDER, "W-5", order.total(), "a@example.com", "PAYU");
        payment.markPaid(order.total(), CLOCK);
        when(payments.findFirstByKindAndReferenceAndStatusOrderByIdDesc(PaymentKind.ORDER, "W-5", PaymentStatus.PAID))
                .thenReturn(Optional.of(payment));
        assertThatThrownBy(() -> service.refundOrder(5L, new RefundCommand(BigDecimal.ONE, "x", false), "k"))
                .hasMessageContaining("PAYU");

        order.changeStatus(OrderStatus.SHIPPED, "x");
        assertThatThrownBy(() -> service.refundOrder(5L, new RefundCommand(BigDecimal.ONE, "x", true), "k"))
                .hasMessageContaining("nie można już anulować");
        assertThatThrownBy(() -> service.refundOrder(6L, new RefundCommand(BigDecimal.ONE, "x", false), "k"))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.refundPrint(7L, new RefundCommand(BigDecimal.ONE, "x", false), "k"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void refundHistoryNeedsAnExistingOrder() {
        when(orders.findByIdAndDeletedAtIsNull(5L)).thenReturn(Optional.of(order));
        Refund earlier = new Refund(PaymentKind.ORDER, "W-5", BigDecimal.ONE, "x", RefundMethod.MANUAL, null, false, "k");
        when(refunds.findByKindAndReferenceOrderByIdDesc(PaymentKind.ORDER, "W-5")).thenReturn(List.of(earlier));

        assertThat(service.forOrder(5L)).containsExactly(earlier);
        assertThatThrownBy(() -> service.forOrder(6L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.forPrint(6L)).isInstanceOf(NotFoundException.class);
    }
}
