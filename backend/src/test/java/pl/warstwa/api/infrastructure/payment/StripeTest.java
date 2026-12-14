package pl.warstwa.api.infrastructure.payment;

import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StripeTest {

    private static final String SECRET = "whsec_testowy";
    private static final Instant NOW = Instant.parse("2026-11-07T12:00:00Z");

    private static String signature(String payload, String secret, Instant signedAt) {
        return StripeTestSignatures.sign(payload, secret, signedAt);
    }

    @Test
    void genuineSignatureIsAccepted() {
        String payload = "{\"type\":\"checkout.session.completed\"}";

        assertThat(StripeSignature.isValid(payload, signature(payload, SECRET, NOW), SECRET, NOW)).isTrue();
        assertThat(StripeSignature.isValid(payload, "t=1,v0=abc," + signature(payload, SECRET, NOW).substring(
                signature(payload, SECRET, NOW).indexOf(",") + 1) + ",t=" + NOW.getEpochSecond(), SECRET, NOW)).isTrue();
    }

    @Test
    void forgedChangedOrOldSignaturesAreRejected() {
        String payload = "{\"amount_total\":7916}";

        assertThat(StripeSignature.isValid(payload, signature(payload, "zly-sekret", NOW), SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid("{\"amount_total\":1}", signature(payload, SECRET, NOW), SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid(payload, signature(payload, SECRET, NOW.minusSeconds(600)), SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid(payload, "v1=abc", SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid(payload, "t=abc,v1=00", SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid(payload, null, SECRET, NOW)).isFalse();
        assertThat(StripeSignature.isValid(payload, signature(payload, "x", NOW), "", NOW)).isFalse();
    }

    @Test
    void checkoutSessionAsksForBlikP24AndCardInGrosze() {
        Payment payment = new Payment("abc-123", PaymentKind.ORDER, "W-2611-0001", new BigDecimal("79.16"),
                "anna@example.com", StripePaymentGateway.NAME);

        MultiValueMap<String, String> form = StripePaymentGateway.sessionForm(payment, "Zamówienie W-2611-0001",
                "https://sklep.example/pl/pay/abc-123");

        assertThat(form.get("payment_method_types[]")).containsExactly("blik", "p24", "card");
        assertThat(form.getFirst("line_items[0][price_data][unit_amount]")).isEqualTo("7916");
        assertThat(form.getFirst("line_items[0][price_data][currency]")).isEqualTo("pln");
        assertThat(form.getFirst("client_reference_id")).isEqualTo("abc-123");
        assertThat(form.getFirst("success_url")).isEqualTo("https://sklep.example/pl/pay/abc-123");
    }

    @Test
    void paymentIsPaidOnceAndOnlyWithTheRightAmount() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Payment payment = new Payment("p", PaymentKind.ORDER, "W-1", new BigDecimal("15.00"), "a@b.pl", "SANDBOX");

        assertThatThrownBy(() -> payment.markPaid(new BigDecimal("1.00"), clock)).isInstanceOf(InvalidOperationException.class);
        assertThat(payment.markPaid(new BigDecimal("15"), clock)).isTrue();
        assertThat(payment.markPaid(new BigDecimal("15"), clock)).isFalse();
        payment.markFailed();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getPaidAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> new Payment("x", PaymentKind.ORDER, "W-2", BigDecimal.ZERO, "a@b.pl", "SANDBOX"))
                .isInstanceOf(InvalidOperationException.class);
    }
}
