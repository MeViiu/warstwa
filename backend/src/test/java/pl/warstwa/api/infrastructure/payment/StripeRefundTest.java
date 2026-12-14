package pl.warstwa.api.infrastructure.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Zwrot przez API Stripe, bez sieci: odpowiedzi Stripe podstawia MockRestServiceServer. */
class StripeRefundTest {

    private MockRestServiceServer stripe;
    private StripePaymentGateway gateway;
    private Payment payment;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        stripe = MockRestServiceServer.bindTo(builder).build();
        gateway = new StripePaymentGateway(builder, "sk_test_x");
        payment = new Payment("pay-1", PaymentKind.ORDER, "W-1", new BigDecimal("79.16"), "a@b.pl",
                StripePaymentGateway.NAME);
        payment.attachProviderReference("cs_test_1");
    }

    @Test
    void refundFindsPaymentIntentInSessionAndSendsAmountInGroszeWithIdempotencyKey() {
        stripe.expect(requestTo("https://api.stripe.com/v1/checkout/sessions/cs_test_1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"payment_intent\":\"pi_123\"}", MediaType.APPLICATION_JSON));
        stripe.expect(requestTo("https://api.stripe.com/v1/refunds"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "klucz-1"))
                .andExpect(content().formDataContains(java.util.Map.of("payment_intent", "pi_123", "amount", "1050")))
                .andRespond(withSuccess("{\"id\":\"re_1\",\"status\":\"succeeded\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.refund(payment, new BigDecimal("10.50"), "klucz-1")).isEqualTo("re_1");
        assertThat(payment.getProviderPaymentId()).isEqualTo("pi_123");
        stripe.verify();
    }

    @Test
    void knownPaymentIntentSkipsSessionLookup() {
        payment.attachProviderPayment("pi_9");
        stripe.expect(requestTo("https://api.stripe.com/v1/refunds"))
                .andRespond(withSuccess("{\"id\":\"re_2\",\"status\":\"pending\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.refund(payment, BigDecimal.ONE, "k")).isEqualTo("re_2");
        stripe.verify();
    }

    @Test
    void stripeErrorIsShownWithoutTheRestOfTheResponse() {
        payment.attachProviderPayment("pi_9");
        stripe.expect(requestTo("https://api.stripe.com/v1/refunds"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"Charge has already been refunded.\",\"request_log_url\":\"x\"}}"));

        assertThatThrownBy(() -> gateway.refund(payment, BigDecimal.ONE, "k"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Stripe odrzucił zwrot: Charge has already been refunded.");
    }

    @Test
    void failedRefundAndMissingPaymentIntentAreErrors() {
        stripe.expect(requestTo("https://api.stripe.com/v1/checkout/sessions/cs_test_1"))
                .andRespond(withSuccess("{\"payment_intent\":null}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> gateway.refund(payment, BigDecimal.ONE, "k")).hasMessageContaining("nie zna wpłaty");

        stripe.reset();
        payment.attachProviderPayment("pi_9");
        stripe.expect(requestTo("https://api.stripe.com/v1/refunds"))
                .andRespond(withSuccess("{\"id\":\"re_3\",\"status\":\"failed\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> gateway.refund(payment, BigDecimal.ONE, "k")).hasMessageContaining("nie wykonał zwrotu");
    }
}
