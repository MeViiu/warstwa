package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.IntegrationTestBase;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

/** Zwroty: częściowy i pełny z anulowaniem, zwrot ręczny, uprawnienia i kod rabatowy anulowanego zamówienia. */
class RefundIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    private long productId;

    @BeforeEach
    void createProduct() throws Exception {
        productId = idFrom(postAs(OWNER, "/api/v1/products", Map.of("sku", "ZW-1", "name", "Wazon", "price", 39.58,
                "quantity", 5, "minQuantity", 1)));
        postAs(MANAGER, "/api/v1/discount-codes", Map.of("code", "ZWROT-5", "type", "AMOUNT", "value", 5,
                "scope", "SHOP", "active", true));
    }

    /** Zamówienie ze sklepu na 2 wazony (79,16 zł bez kodu); zwraca numer. */
    private String placeOrder(String code) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of("customerName", "Anna Nowak",
                "customerEmail", "anna@example.com", "lines", List.of(Map.of("sku", "ZW-1", "quantity", 2))));
        if (code != null) {
            body.put("discountCode", code);
        }
        return json(mvc.perform(withJson(post("/api/v1/public/orders"), body).header("X-Shop-Key", SHOP_KEY)))
                .get("number").asText();
    }

    private String payOnline(String number) throws Exception {
        String publicId = json(mvc.perform(post("/api/v1/public/orders/" + number + "/payment")
                .header("X-Shop-Key", SHOP_KEY))).get("publicId").asText();
        mvc.perform(withJson(post("/api/v1/public/payments/" + publicId + "/sandbox"), Map.of("paid", true))
                .header("X-Shop-Key", SHOP_KEY)).andExpect(status().isOk());
        return publicId;
    }

    private long orderId(String number) throws Exception {
        for (JsonNode order : json(getAs(OWNER, "/api/v1/orders"))) {
            if (order.get("number").asText().equals(number)) {
                return order.get("id").asLong();
            }
        }
        throw new AssertionError("Brak zamówienia " + number);
    }

    @Test
    void partialThenFullRefundWithCancellationReturnsMoneyAndStock() throws Exception {
        String number = placeOrder(null);
        String publicId = payOnline(number);
        long id = orderId(number);

        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("amount", 10, "reason", "Rysa na wazonie"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.method").value("ONLINE"))
                .andExpect(jsonPath("$.cancelled").value(false));
        getAs(SALES, "/api/v1/orders/" + id)
                .andExpect(jsonPath("$.refundedAmount").value(10.0))
                .andExpect(jsonPath("$.refundable").value(69.16))
                .andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/v1/public/payments/" + publicId).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.refundedAmount").value(10.0));

        postAs(OWNER, "/api/v1/orders/" + id + "/refunds", Map.of("reason", "Klient rezygnuje", "cancel", true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(69.16))
                .andExpect(jsonPath("$.cancelled").value(true));

        getAs(SALES, "/api/v1/orders/" + id)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundable").value(0));
        getAs(OWNER, "/api/v1/products/" + productId).andExpect(jsonPath("$.quantity").value(5));
        mvc.perform(get("/api/v1/public/payments/" + publicId).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        getAs(SALES, "/api/v1/orders/" + id + "/refunds")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reason").value("Klient rezygnuje"));
        getAs(OWNER, "/api/v1/emails").andExpect(jsonPath("$[0].body").value(containsString("anulowaliśmy " + number)));

        postAs(OWNER, "/api/v1/orders/" + id + "/refunds", Map.of("amount", 1, "reason", "Jeszcze raz"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("0,00 zł")));
    }

    @Test
    void onlyManagersRefundAndOnlyPaidOrders() throws Exception {
        String number = placeOrder(null);
        long id = orderId(number);

        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("reason", "Pomyłka"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("nie zostało opłacone")));
        payOnline(number);
        postAs(SALES, "/api/v1/orders/" + id + "/refunds", Map.of("reason", "Pomyłka")).andExpect(status().isForbidden());
        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("reason", " ")).andExpect(status().isBadRequest());
        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("amount", 100, "reason", "Za dużo"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("79,16 zł")));
        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("amount", 1.005, "reason", "Grosze"))
                .andExpect(status().isBadRequest());

        getAs(SALES, "/api/v1/orders/" + id).andExpect(jsonPath("$.refundedAmount").value(0));
    }

    @Test
    void manuallyPaidShippedOrderIsRefundedManuallyButNotCancelled() throws Exception {
        String number = placeOrder(null);
        long id = orderId(number);
        patchAs(SALES, "/api/v1/orders/" + id + "/status", Map.of("status", "PAID")).andExpect(status().isOk());
        patchAs(SALES, "/api/v1/orders/" + id + "/status", Map.of("status", "SHIPPED")).andExpect(status().isOk());

        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("reason", "Zwrot towaru", "cancel", true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("nie można już anulować")));
        getAs(SALES, "/api/v1/orders/" + id).andExpect(jsonPath("$.refundedAmount").value(0));

        postAs(MANAGER, "/api/v1/orders/" + id + "/refunds", Map.of("reason", "Zwrot towaru"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.method").value("MANUAL"))
                .andExpect(jsonPath("$.amount").value(79.16));
        getAs(SALES, "/api/v1/orders/" + id).andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @Test
    void cancellingOrderGivesDiscountCodeUseBack() throws Exception {
        String number = placeOrder("zwrot-5");
        getAs(MANAGER, "/api/v1/discount-codes").andExpect(jsonPath("$[0].usedCount").value(1));

        patchAs(SALES, "/api/v1/orders/" + orderId(number) + "/status", Map.of("status", "CANCELLED"))
                .andExpect(status().isOk());

        getAs(MANAGER, "/api/v1/discount-codes").andExpect(jsonPath("$[0].usedCount").value(0));
    }
}
