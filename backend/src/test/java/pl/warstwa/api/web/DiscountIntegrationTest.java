package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.quote.TestModels;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

/** Kody rabatowe: zarządzanie, podgląd w koszyku, użycie w zamówieniu i zleceniu druku, limit i płatność. */
class DiscountIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    @BeforeEach
    void setUp() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "RAB-1", "name", "Doniczka", "price", 50, "quantity", 10,
                "minQuantity", 1));
        postAs(MANAGER, "/api/v1/discount-codes", Map.of("code", "lato-10", "description", "Lato", "type", "PERCENT",
                "value", 10, "scope", "ALL", "maxUses", 1, "active", true)).andExpect(status().isCreated());
        postAs(MANAGER, "/api/v1/discount-codes", Map.of("code", "DRUK-20", "type", "AMOUNT", "value", 20,
                "scope", "PRINT", "minOrderValue", 30, "active", true)).andExpect(status().isCreated());
    }

    private ResultActions placeOrder(String code) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("customerName", "Anna", "customerEmail", "anna@example.com",
                "lines", List.of(Map.of("sku", "RAB-1", "quantity", 2))));
        if (code != null) {
            body.put("discountCode", code);
        }
        return mvc.perform(withJson(post("/api/v1/public/orders"), body).header("X-Shop-Key", SHOP_KEY));
    }

    private ResultActions check(String code, String scope, int goods) throws Exception {
        return mvc.perform(withJson(post("/api/v1/public/discounts/check"),
                Map.of("code", code, "scope", scope, "goodsValue", goods)).header("X-Shop-Key", SHOP_KEY));
    }

    @Test
    void previewShowsDiscountWithoutUsingTheCode() throws Exception {
        check("LATO-10", "SHOP", 100).andExpect(jsonPath("$.amount").value(10.0)).andExpect(jsonPath("$.code").value("LATO-10"));
        check("lato-10", "SHOP", 100).andExpect(status().isOk());
        check("NIE-MA", "SHOP", 100).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Nie ma takiego kodu rabatowego"));
        check("DRUK-20", "SHOP", 100).andExpect(jsonPath("$.detail").value("Ten kod dotyczy tylko druku z pliku"));
        getAs(MANAGER, "/api/v1/discount-codes").andExpect(jsonPath("$[0].usedCount").value(0));
    }

    @Test
    void orderWithCodeIsCheaperAndPaymentChargesDiscountedTotal() throws Exception {
        JsonNode order = json(placeOrder("lato-10").andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(90.0))
                .andExpect(jsonPath("$.discountAmount").value(10.0))
                .andExpect(jsonPath("$.discountCode").value("LATO-10")));

        JsonNode payment = json(mvc.perform(post("/api/v1/public/orders/" + order.get("number").asText() + "/payment")
                .header("X-Shop-Key", SHOP_KEY)));
        mvc.perform(get("/api/v1/public/payments/" + payment.get("publicId").asText()).header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.amount").value(90.0));
        getAs(SALES, "/api/v1/orders").andExpect(jsonPath("$[?(@.discountCode == 'LATO-10')].total").value(90.0));
        getAs(OWNER, "/api/v1/emails").andExpect(jsonPath("$[0].body")
                .value(org.hamcrest.Matchers.containsString("Rabat (LATO-10): -10,00 zł")));
    }

    @Test
    void usageLimitStopsSecondOrderAndRejectedCodeLeavesStockUntouched() throws Exception {
        placeOrder("LATO-10").andExpect(status().isCreated());

        placeOrder("LATO-10").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Limit użyć tego kodu został wyczerpany"));
        mvc.perform(get("/api/v1/public/products"))
                .andExpect(jsonPath("$[?(@.sku == 'RAB-1')].inStock").value(8));
        getAs(MANAGER, "/api/v1/discount-codes").andExpect(jsonPath("$[?(@.code == 'LATO-10')].usedCount").value(1));
    }

    @Test
    void printCodeLowersPrintPriceButNotShipping() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "kostka.stl", "application/octet-stream",
                TestModels.binaryCube(50));
        JsonNode quote = json(mvc.perform(multipart("/api/v1/public/quotes").file(file).header("X-Shop-Key", SHOP_KEY)
                .param("material", "PLA").param("quantity", "2")));
        Map<String, Object> customer = new HashMap<>(Map.of("name", "Ewa", "email", "ewa@example.com",
                "shippingMethod", "PARCEL_LOCKER", "lockerCode", "WAW01M", "discountCode", "druk-20"));

        mvc.perform(withJson(post("/api/v1/public/quotes/" + quote.get("id").asLong() + "/order"), customer)
                        .header("X-Shop-Key", SHOP_KEY).header("X-Quote-Token", quote.get("token").asText()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(79.16))
                .andExpect(jsonPath("$.discount").value(20.0))
                .andExpect(jsonPath("$.shipping").value(14.99))
                .andExpect(jsonPath("$.total").value(74.15));
    }

    @Test
    void onlyManagementManagesCodesAndDuplicatesAreRejected() throws Exception {
        getAs(SALES, "/api/v1/discount-codes").andExpect(status().isForbidden());
        postAs(OWNER, "/api/v1/discount-codes", Map.of("code", "LATO-10", "type", "AMOUNT", "value", 5, "active", true))
                .andExpect(status().isConflict());
        postAs(OWNER, "/api/v1/discount-codes", Map.of("code", "X", "type", "AMOUNT", "value", 5, "active", true))
                .andExpect(status().isConflict());
        mvc.perform(withJson(post("/api/v1/public/discounts/check"),
                Map.of("code", "LATO-10", "scope", "SHOP", "goodsValue", 10))).andExpect(status().isForbidden());
    }
}
