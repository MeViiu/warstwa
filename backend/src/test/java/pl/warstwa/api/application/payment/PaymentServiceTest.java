package pl.warstwa.api.application.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;
import pl.warstwa.api.infrastructure.payment.SandboxPaymentGateway;
import pl.warstwa.api.infrastructure.payment.StripeTestSignatures;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PaymentRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.security.ShopProperties;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Płatności online bez bazy danych i bez operatora (atrapy). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-13T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final String SECRET = "whsec_test";

    private static CustomerOrder order(String number) {
        CustomerOrder order = new CustomerOrder(number, "Anna Nowak", "anna@example.com", "sklep");
        order.addItem(new Product("BRL-1", "Brelok", new BigDecimal("23.00"), BigDecimal.TEN, BigDecimal.ONE, null), 2);
        return order;
    }


    @Mock
    private PaymentRepository payments;
    @Mock
    private OrderRepository orders;
    @Mock
    private PrintRequestRepository printRequests;
    @Mock
    private PrintRequestService printRequestService;
    @Mock
    private PaymentGateway gateway;
    @Mock
    private CustomerNotifications notifications;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = service(true);
        when(gateway.name()).thenReturn(SandboxPaymentGateway.NAME);
        when(payments.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(gateway.start(any(), anyString(), anyString()))
                .thenReturn(new PaymentGateway.Checkout("https://platnosci/abc", "ref-1"));
    }

    private PaymentService service(boolean sandbox) {
        return new PaymentService(payments, orders, printRequests, printRequestService, gateway,
                new PaymentProperties(sandbox, null, SECRET), notifications, new ObjectMapper(),
                new ShopProperties("klucz", "http://sklep.lan/"), CLOCK);
    }

    @Test
    void newOrderStartsPaymentForItsTotalAndReturnsToTheShopInItsLanguage() {
        when(orders.findByNumberAndDeletedAtIsNull("W-1")).thenReturn(Optional.of(order("W-1")));

        PaymentService.StartedPayment started = service.startForOrder("W-1", "en");

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(saved.capture());
        assertThat(saved.getValue().getAmount()).isEqualByComparingTo("46.00");
        assertThat(saved.getValue().getProviderReference()).isEqualTo("ref-1");
        verify(gateway).start(any(), eq("Zamówienie W-1"), eq("http://sklep.lan/en/pay/" + started.publicId()));
        assertThat(started.redirectUrl()).isEqualTo("https://platnosci/abc");

        service.startForOrder("W-1", "de");
        verify(gateway).start(any(), anyString(), org.mockito.ArgumentMatchers.startsWith("http://sklep.lan/pl/pay/"));
    }

    @Test
    void paidOrUnknownOrdersCannotBePaidAgain() {
        CustomerOrder paid = order("W-2");
        paid.changeStatus(OrderStatus.PAID, "x");
        when(orders.findByNumberAndDeletedAtIsNull("W-2")).thenReturn(Optional.of(paid));
        CustomerOrder noEmail = new CustomerOrder("W-3", "Jan", null, "x");
        noEmail.addItem(new Product("A", "A", BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ONE, null), 1);
        when(orders.findByNumberAndDeletedAtIsNull("W-3")).thenReturn(Optional.of(noEmail));

        assertThatThrownBy(() -> service.startForOrder("W-2", "pl")).hasMessageContaining("już opłacone");
        assertThatThrownBy(() -> service.startForOrder("W-3", "pl")).hasMessageContaining("e-mail");
        assertThatThrownBy(() -> service.startForOrder("W-404", "pl")).isInstanceOf(NotFoundException.class);
        verify(payments, never()).save(any());
    }

    @Test
    void sandboxConfirmationMarksOrderPaidAndTellsTheCustomer() {
        CustomerOrder order = order("W-1");
        Payment payment = new Payment("p-1", PaymentKind.ORDER, "W-1", order.total(), "anna@example.com",
                SandboxPaymentGateway.NAME);
        when(payments.findByPublicId("p-1")).thenReturn(Optional.of(payment));
        when(orders.findByNumberAndDeletedAtIsNull("W-1")).thenReturn(Optional.of(order));

        assertThat(service.sandboxResult("p-1", true).getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(notifications).orderStatusChanged(order);

        service.sandboxResult("p-1", true);
        verify(notifications).orderStatusChanged(order);
    }

    @Test
    void sandboxWorksOnlyInTestModeAndCanFail() {
        Payment payment = new Payment("p-2", PaymentKind.ORDER, "W-1", BigDecimal.TEN, "a@example.com",
                SandboxPaymentGateway.NAME);
        when(payments.findByPublicId("p-2")).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service(false).sandboxResult("p-2", true)).isInstanceOf(NotFoundException.class);
        assertThat(service.sandboxResult("p-2", false).getStatus()).isEqualTo(PaymentStatus.FAILED);
        Payment stripe = new Payment("p-3", PaymentKind.ORDER, "W-1", BigDecimal.TEN, "a@example.com", "STRIPE");
        when(payments.findByPublicId("p-3")).thenReturn(Optional.of(stripe));
        assertThatThrownBy(() -> service.sandboxResult("p-3", true)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.status("brak")).isInstanceOf(NotFoundException.class);
    }

    private String event(String type, String paymentStatus, long grosze) {
        return "{\"type\":\"" + type + "\",\"data\":{\"object\":{\"client_reference_id\":\"p-4\","
                + "\"payment_status\":\"" + paymentStatus + "\",\"amount_total\":" + grosze
                + ",\"payment_intent\":\"pi_1\"}}}";
    }

    @Test
    void signedStripeEventPaysOrderAndForgedOneIsRejected() {
        CustomerOrder order = order("W-4");
        Payment payment = new Payment("p-4", PaymentKind.ORDER, "W-4", order.total(), "a@example.com", "STRIPE");
        when(payments.findByPublicId("p-4")).thenReturn(Optional.of(payment));
        when(orders.findByNumberAndDeletedAtIsNull("W-4")).thenReturn(Optional.of(order));
        String paid = event("checkout.session.completed", "paid", 4600);

        assertThat(service.stripeEvent(paid, "t=1,v1=podrobiony")).isFalse();
        assertThat(payment.getStatus()).isNotEqualTo(PaymentStatus.PAID);
        assertThat(service.stripeEvent(paid, StripeTestSignatures.sign(paid, SECRET, NOW))).isTrue();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getProviderPaymentId()).isEqualTo("pi_1");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void stripeEventsThatDoNotPayChangeNothingOrFailThePayment() {
        Payment payment = new Payment("p-4", PaymentKind.ORDER, "W-4", new BigDecimal("46.00"), "a@example.com", "STRIPE");
        when(payments.findByPublicId("p-4")).thenReturn(Optional.of(payment));
        String unpaid = event("checkout.session.completed", "unpaid", 4600);
        String other = event("customer.created", "paid", 4600);
        String noReference = "{\"type\":\"checkout.session.completed\",\"data\":{\"object\":{}}}";
        String expired = event("checkout.session.expired", "unpaid", 4600);

        assertThat(service.stripeEvent(unpaid, StripeTestSignatures.sign(unpaid, SECRET, NOW))).isTrue();
        assertThat(service.stripeEvent(other, StripeTestSignatures.sign(other, SECRET, NOW))).isTrue();
        assertThat(service.stripeEvent(noReference, StripeTestSignatures.sign(noReference, SECRET, NOW))).isTrue();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(service.stripeEvent(expired, StripeTestSignatures.sign(expired, SECRET, NOW))).isTrue();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        String broken = "{nie json";
        assertThatThrownBy(() -> service.stripeEvent(broken, StripeTestSignatures.sign(broken, SECRET, NOW)))
                .isInstanceOf(InvalidOperationException.class);
    }
}
