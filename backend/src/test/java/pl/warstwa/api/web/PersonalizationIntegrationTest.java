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
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

/** Napis klienta na produkcie: konfiguracja, walidacja, dopłata, zapis w zamówieniu i w mailu. */
class PersonalizationIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    @BeforeEach
    void createProducts() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "BRL-IMIE", "name", "Brelok z imieniem", "price", 15,
                "quantity", 20, "minQuantity", 1, "personalizationLabel", "Imię na breloku",
                "personalizationMaxLength", 12, "personalizationSurcharge", 4.5)).andExpect(status().isCreated());
        postAs(OWNER, "/api/v1/products", Map.of("sku", "DON-PLAIN", "name", "Doniczka", "price", 39,
                "quantity", 5, "minQuantity", 1)).andExpect(status().isCreated());
    }

    private ResultActions order(String sku, String text) throws Exception {
        Map<String, Object> line = new java.util.HashMap<>(Map.of("sku", sku, "quantity", 2));
        if (text != null) {
            line.put("personalization", text);
        }
        return mvc.perform(withJson(post("/api/v1/public/orders"), Map.of("customerName", "Anna Nowak",
                "customerEmail", "anna@example.com", "lines", List.of(line))).header("X-Shop-Key", SHOP_KEY));
    }

    @Test
    void catalogShowsOnlyProductsThatCanBePersonalized() throws Exception {
        mvc.perform(get("/api/v1/public/products"))
                .andExpect(jsonPath("$[?(@.sku == 'BRL-IMIE')].personalization.maxLength").value(12))
                .andExpect(jsonPath("$[?(@.sku == 'BRL-IMIE')].personalization.surcharge").value(4.5))
                .andExpect(jsonPath("$[?(@.sku == 'DON-PLAIN')].personalization").value(org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.nullValue())));
    }

    @Test
    void textAddsSurchargeAndIsStoredWithTheLineAndInTheMail() throws Exception {
        order("BRL-IMIE", "  Zoë   i Ola ").andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(39.0));

        long id = json(getAs(SALES, "/api/v1/orders")).get(0).get("id").asLong();
        getAs(SALES, "/api/v1/orders/" + id)
                .andExpect(jsonPath("$.items[0].personalization").value("Zoë i Ola"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(19.5));
        getAs(MANAGER, "/api/v1/emails").andExpect(jsonPath("$[0].body")
                .value(org.hamcrest.Matchers.containsString("napis: „Zoë i Ola”")));
    }

    @Test
    void orderWithoutTextCostsBasePrice() throws Exception {
        order("BRL-IMIE", null).andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(30.0));
    }

    @Test
    void invalidOrTooLongTextAndProductWithoutPersonalizationAreRefused() throws Exception {
        order("BRL-IMIE", "x".repeat(13)).andExpect(status().isConflict());
        order("BRL-IMIE", "Ala 😀").andExpect(status().isConflict());
        order("DON-PLAIN", "Ola").andExpect(status().isConflict());
        getAs(SALES, "/api/v1/orders").andExpect(jsonPath("$.length()").value(0));
        getAs(OWNER, "/api/v1/products").andExpect(jsonPath("$[?(@.sku == 'BRL-IMIE')].quantity").value(20));
    }
}
