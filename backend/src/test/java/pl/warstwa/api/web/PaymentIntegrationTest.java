package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.quote.TestModels;
import pl.warstwa.api.infrastructure.payment.StripeTestSignatures;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

/** Płatność za zamówienie i za zlecenie druku: tryb testowy i powiadomienia Stripe. */
class PaymentIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";
    private static final String WEBHOOK_SECRET = "whsec_testowy_sekret";

    private String orderNumber;

    @BeforeEach
    void placeOrder() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "PAY-1", "name", "Brelok", "price", 39.58, "quantity", 5,
                "minQuantity", 1));
        var request = withJson(post("/api/v1/public/orders"), Map.of("customerName", "Anna Nowak",
                "customerEmail", "anna@example.com", "lines", List.of(Map.of("sku", "PAY-1", "quantity", 2))));
        orderNumber = json(mvc.perform(request.header("X-Shop-Key", SHOP_KEY))).get("number").asText();
    }

    private JsonNode startOrderPayment() throws Exception {
        return json(mvc.perform(post("/api/v1/public/orders/" + orderNumber + "/payment").param("lang", "en")
                .header("X-Shop-Key", SHOP_KEY)).andExpect(status().isCreated()));
    }

    private String orderStatus() throws Exception {
        for (JsonNode order : json(getAs(SALES, "/api/v1/orders"))) {
            if (order.get("number").asText().equals(orderNumber)) {
                return order.get("status").asText();
            }
        }
        throw new AssertionError("Brak zamówienia");
    }

    private org.springframework.test.web.servlet.ResultActions webhook(String payload, String signature) throws Exception {
        var request = post("/api/v1/public/payments/stripe/webhook").contentType(MediaType.APPLICATION_JSON).content(payload);
        return mvc.perform(signature == null ? request : request.header("Stripe-Signature", signature));
    }

    private static String stripeEvent(String type, String publicId, long amountGrosze) {
        return "{\"type\":\"" + type + "\",\"data\":{\"object\":{\"client_reference_id\":\"" + publicId
                + "\",\"payment_status\":\"paid\",\"amount_total\":" + amountGrosze + "}}}";
    }

    @Test
    void sandboxPaymentMarksOrderPaidAndEmailsCustomer() throws Exception {
        JsonNode started = startOrderPayment();
        String publicId = started.get("publicId").asText();
        assertThat(started.get("redirectUrl").asText()).isEqualTo("http://localhost:8081/en/pay/" + publicId + "/sandbox");

        mvc.perform(get("/api/v1/public/payments/" + publicId).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(79.16))
                .andExpect(jsonPath("$.sandbox").value(true));
        mvc.perform(withJson(post("/api/v1/public/payments/" + publicId + "/sandbox"), Map.of("paid", true))
                        .header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.status").value("PAID"));

        assertThat(orderStatus()).isEqualTo("PAID");
        getAs(OWNER, "/api/v1/emails").andExpect(jsonPath("$[0].body")
                .value(org.hamcrest.Matchers.containsString("Otrzymaliśmy płatność")));
        mvc.perform(post("/api/v1/public/orders/" + orderNumber + "/payment").header("X-Shop-Key", SHOP_KEY))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectedSandboxPaymentCanBeRetried() throws Exception {
        String first = startOrderPayment().get("publicId").asText();
        mvc.perform(withJson(post("/api/v1/public/payments/" + first + "/sandbox"), Map.of("paid", false))
                .header("X-Shop-Key", SHOP_KEY)).andExpect(jsonPath("$.status").value("FAILED"));

        assertThat(orderStatus()).isEqualTo("NEW");
        assertThat(startOrderPayment().get("publicId").asText()).isNotEqualTo(first);
    }

    @Test
    void signedStripeEventPaysOnceAndForgeriesChangeNothing() throws Exception {
        String publicId = startOrderPayment().get("publicId").asText();
        String forged = stripeEvent("checkout.session.completed", publicId, 7916);

        webhook(forged, "t=" + Instant.now().getEpochSecond() + ",v1=" + "0".repeat(64)).andExpect(status().isBadRequest());
        webhook(forged, null).andExpect(status().isBadRequest());
        assertThat(orderStatus()).isEqualTo("NEW");

        String tooLittle = stripeEvent("checkout.session.completed", publicId, 100);
        webhook(tooLittle, StripeTestSignatures.sign(tooLittle, WEBHOOK_SECRET,
                Instant.now())).andExpect(status().isConflict());
        assertThat(orderStatus()).isEqualTo("NEW");

        String genuine = stripeEvent("checkout.session.completed", publicId, 7916);
        String signature = StripeTestSignatures.sign(genuine, WEBHOOK_SECRET, Instant.now());
        webhook(genuine, signature).andExpect(status().isOk());
        webhook(genuine, signature).andExpect(status().isOk());

        assertThat(orderStatus()).isEqualTo("PAID");
        mvc.perform(get("/api/v1/public/payments/" + publicId).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void printRequestCanBePaidOnlyAfterAcceptanceAndWithTrackingCode() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "kostka.stl", "application/octet-stream",
                TestModels.binaryCube(50));
        JsonNode quote = json(mvc.perform(multipart("/api/v1/public/quotes").file(file).header("X-Shop-Key", SHOP_KEY)
                .param("material", "PLA").param("quantity", "2")));
        Map<String, Object> customer = new HashMap<>(Map.of("name", "Ewa", "email", "ewa@example.com",
                "shippingMethod", "PICKUP"));
        JsonNode ordered = json(mvc.perform(withJson(post("/api/v1/public/quotes/" + quote.get("id").asLong() + "/order"),
                customer).header("X-Shop-Key", SHOP_KEY).header("X-Quote-Token", quote.get("token").asText())));
        String number = ordered.get("number").asText();
        String code = ordered.get("trackingCode").asText();
        var pay = post("/api/v1/public/print-requests/" + number + "/payment").param("code", code)
                .header("X-Shop-Key", SHOP_KEY);

        mvc.perform(pay).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("po potwierdzeniu")));
        patchAs(MANAGER, "/api/v1/print-requests/" + quote.get("id").asLong() + "/status", Map.of("status", "ACCEPTED"));
        mvc.perform(post("/api/v1/public/print-requests/" + number + "/payment").param("code", "ZLYKOD12")
                .header("X-Shop-Key", SHOP_KEY)).andExpect(status().isNotFound());

        String publicId = json(mvc.perform(pay).andExpect(status().isCreated())).get("publicId").asText();
        mvc.perform(withJson(post("/api/v1/public/payments/" + publicId + "/sandbox"), Map.of("paid", true))
                .header("X-Shop-Key", SHOP_KEY)).andExpect(jsonPath("$.amount").value(79.16));

        mvc.perform(get("/api/v1/public/print-requests/" + number).param("code", code).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.paid").value(true))
                .andExpect(jsonPath("$.payable").value(false));
        getAs(MANAGER, "/api/v1/print-requests/" + quote.get("id").asLong()).andExpect(jsonPath("$.paidAt").isNotEmpty());
        getAs(OWNER, "/api/v1/emails").andExpect(jsonPath("$[0].subject")
                .value(org.hamcrest.Matchers.endsWith("płatność przyjęta")));
    }

    @Test
    void paymentEndpointsNeedShopKey() throws Exception {
        mvc.perform(post("/api/v1/public/orders/" + orderNumber + "/payment")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/public/payments/cokolwiek")).andExpect(status().isForbidden());
    }
}
