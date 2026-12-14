package pl.warstwa.api.infrastructure.payment;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import pl.warstwa.api.application.payment.PaymentGateway;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.payment.Payment;

import java.math.BigDecimal;

/**
 * Stripe Checkout: jedna strona płatności z BLIK, Przelewy24 i kartą. Dane karty wpisuje klient u Stripe,
 * więc nigdy nie przechodzą przez nasz serwer. Potwierdzenie przychodzi podpisanym powiadomieniem (webhook).
 */
public class StripePaymentGateway implements PaymentGateway {

    public static final String NAME = "STRIPE";
    private static final BigDecimal GROSZE = BigDecimal.valueOf(100);

    private final RestClient stripe;

    public StripePaymentGateway(RestClient.Builder builder, String secretKey) {
        this.stripe = builder.baseUrl("https://api.stripe.com")
                .defaultHeaders(headers -> headers.setBasicAuth(secretKey, ""))
                .build();
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Checkout start(Payment payment, String description, String returnUrl) {
        JsonNode session = stripe.post().uri("/v1/checkout/sessions")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(sessionForm(payment, description, returnUrl))
                .retrieve()
                .body(JsonNode.class);
        if (session == null || !session.hasNonNull("url")) {
            throw new IllegalStateException("Stripe nie zwrócił adresu płatności");
        }
        return new Checkout(session.get("url").asText(), session.get("id").asText());
    }

    static MultiValueMap<String, String> sessionForm(Payment payment, String description, String returnUrl) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("mode", "payment");
        form.add("success_url", returnUrl);
        form.add("cancel_url", returnUrl);
        form.add("client_reference_id", payment.getPublicId());
        form.add("customer_email", payment.getCustomerEmail());
        form.add("metadata[payment]", payment.getPublicId());
        form.add("payment_method_types[]", "blik");
        form.add("payment_method_types[]", "p24");
        form.add("payment_method_types[]", "card");
        form.add("line_items[0][quantity]", "1");
        form.add("line_items[0][price_data][currency]", "pln");
        form.add("line_items[0][price_data][unit_amount]",
                payment.getAmount().multiply(GROSZE).toBigIntegerExact().toString());
        form.add("line_items[0][price_data][product_data][name]", description);
        return form;
    }
}
