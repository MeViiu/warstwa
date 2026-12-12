package pl.warstwa.api.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.infrastructure.security.ShopKeyVerifier;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.OWNER;

/** Publiczny katalog produktów dla sklepu WWW oraz weryfikacja klucza X-Shop-Key. */
class PublicShopIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ShopKeyVerifier shopKeyVerifier;

    @BeforeEach
    void createProduct() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "DON-SPI-M", "name", "Doniczka Spiral M",
                "price", 39, "quantity", 5, "minQuantity", 1, "location", "Regał A-1"));
    }

    @Test
    void publicCatalogListsActiveProductsWithoutInternalFields() throws Exception {
        mvc.perform(get("/api/v1/public/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].name").value("Doniczka Spiral M"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].price").value(39))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].availability").value("IN_STOCK"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].inStock").value(5))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].id").isEmpty())
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].minQuantity").isEmpty())
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].location").isEmpty());
    }

    @Test
    void trashedProductsAreHiddenFromPublicCatalog() throws Exception {
        long id = idFrom(postAs(OWNER, "/api/v1/products", Map.of("sku", "UKR-01", "name", "Ukryty",
                "price", 10, "quantity", 2, "minQuantity", 1)));
        deleteAs(OWNER, "/api/v1/products/" + id).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/public/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sku == 'UKR-01')]").isEmpty());
    }

    @Test
    void shopKeyVerifierAcceptsOnlyConfiguredKey() {
        assertThat(shopKeyVerifier.isValid("testowy-klucz-sklepu")).isTrue();
        assertThat(shopKeyVerifier.isValid("zly-klucz")).isFalse();
        assertThat(shopKeyVerifier.isValid("")).isFalse();
        assertThat(shopKeyVerifier.isValid(null)).isFalse();
    }
}