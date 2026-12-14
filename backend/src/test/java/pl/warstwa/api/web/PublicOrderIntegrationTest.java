package pl.warstwa.api.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import pl.warstwa.api.IntegrationTestBase;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.SALES;

class PublicOrderIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    @BeforeEach
    void createProduct() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "DON-SPI-M", "name", "Doniczka Spiral M",
                "price", 39, "quantity", 5, "minQuantity", 1));
    }

    private ResultActions placeOrder(String key, Object body) throws Exception {
        var request = withJson(post("/api/v1/public/orders"), body);
        return mvc.perform(key == null ? request : request.header("X-Shop-Key", key));
    }

    private static Map<String, Object> order(String sku, int quantity) {
        return Map.of("customerName", "Anna Nowak", "customerEmail", "anna@example.com",
                "lines", List.of(Map.of("sku", sku, "quantity", quantity)));
    }

    @Test
    void shopOrderIsPlacedWithServerSidePrices() throws Exception {
        placeOrder(SHOP_KEY, order("don-spi-m", 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").isNotEmpty())
                .andExpect(jsonPath("$.total").value(78.0));

        getAs(SALES, "/api/v1/orders").andExpect(jsonPath("$[?(@.customerEmail == 'anna@example.com')]").isNotEmpty());
        mvc.perform(get("/api/v1/public/products"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].inStock").value(3));
    }

    @Test
    void orderDetailsShowThatShopCreatedIt() throws Exception {
        placeOrder(SHOP_KEY, order("DON-SPI-M", 1)).andExpect(status().isCreated());
        long orderId = json(getAs(SALES, "/api/v1/orders")).get(0).get("id").asLong();

        getAs(SALES, "/api/v1/orders/" + orderId)
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.history[0].changedBy").value("sklep WWW"));
    }

    @Test
    void orderWithoutValidKeyIsRejected() throws Exception {
        placeOrder(null, order("DON-SPI-M", 1)).andExpect(status().isForbidden());
        placeOrder("zly-klucz", order("DON-SPI-M", 1)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/public/products")).andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].inStock").value(5));
    }

    @Test
    void unknownProductAndTooLargeQuantityAreRejected() throws Exception {
        placeOrder(SHOP_KEY, order("NIE-MA", 1)).andExpect(status().isNotFound());
        placeOrder(SHOP_KEY, order("DON-SPI-M", 6)).andExpect(status().isConflict());
        placeOrder(SHOP_KEY, order("DON-SPI-M", 51)).andExpect(status().isBadRequest());
    }

    @Test
    void invalidCustomerDataIsRejected() throws Exception {
        placeOrder(SHOP_KEY, Map.of("customerName", "Anna", "customerEmail", "to-nie-email",
                "lines", List.of(Map.of("sku", "DON-SPI-M", "quantity", 1)))).andExpect(status().isBadRequest());
        placeOrder(SHOP_KEY, Map.of("customerName", "", "customerEmail", "anna@example.com",
                "lines", List.of(Map.of("sku", "DON-SPI-M", "quantity", 1)))).andExpect(status().isBadRequest());
        placeOrder(SHOP_KEY, Map.of("customerName", "Anna", "customerEmail", "anna@example.com",
                "lines", List.of())).andExpect(status().isBadRequest());
    }

    @Test
    void customerGetsConfirmationAndStatusMailsInChosenLanguage() throws Exception {
        java.util.Map<String, Object> body = new java.util.HashMap<>(order("DON-SPI-M", 1));
        body.put("language", "EN");
        placeOrder(SHOP_KEY, body).andExpect(status().isCreated());
        long orderId = json(getAs(SALES, "/api/v1/orders")).get(0).get("id").asLong();

        patchAs(SALES, "/api/v1/orders/" + orderId + "/status", Map.of("status", "PAID")).andExpect(status().isOk());

        getAs(MANAGER, "/api/v1/emails")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].recipient").value("anna@example.com"))
                .andExpect(jsonPath("$[0].subject").value(org.hamcrest.Matchers.endsWith("status update")))
                .andExpect(jsonPath("$[0].body").value(org.hamcrest.Matchers.containsString("received your payment")))
                .andExpect(jsonPath("$[1].subject").value(org.hamcrest.Matchers.endsWith("received")));
    }
}
