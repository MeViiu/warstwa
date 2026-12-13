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

/** Publiczny katalog produktów dla sklepu WWW (z opisami PL/EN i kategorią) oraz weryfikacja klucza X-Shop-Key. */
class PublicShopIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ShopKeyVerifier shopKeyVerifier;

    @BeforeEach
    void createProduct() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.ofEntries(
                Map.entry("sku", "DON-SPI-M"),
                Map.entry("name", "Doniczka Spiral M"),
                Map.entry("nameEn", "Spiral Planter M"),
                Map.entry("price", 39),
                Map.entry("quantity", 5),
                Map.entry("minQuantity", 1),
                Map.entry("location", "Regał A-1"),
                Map.entry("category", "PLANTERS"),
                Map.entry("description", "Nowoczesna doniczka spiralna"),
                Map.entry("descriptionEn", "Modern spiral planter"),
                Map.entry("material", "PLA"),
                Map.entry("color", "Biały"),
                Map.entry("featured", true),
                Map.entry("leadTimeDays", 5)));
    }

    @Test
    void publicCatalogListsActiveProductsWithShopListingAndWithoutInternalFields() throws Exception {
        mvc.perform(get("/api/v1/public/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].name").value("Doniczka Spiral M"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].nameEn").value("Spiral Planter M"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].price").value(39))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].availability").value("IN_STOCK"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].inStock").value(5))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].category").value("PLANTERS"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].description").value("Nowoczesna doniczka spiralna"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].descriptionEn").value("Modern spiral planter"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].material").value("PLA"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].color").value("Biały"))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].featured").value(true))
                .andExpect(jsonPath("$[?(@.sku == 'DON-SPI-M')].leadTimeDays").value(5))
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
