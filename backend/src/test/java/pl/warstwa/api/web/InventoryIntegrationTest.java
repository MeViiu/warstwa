package pl.warstwa.api.web;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.IntegrationTestBase;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;
import static pl.warstwa.api.domain.employee.Role.WAREHOUSE;

class InventoryIntegrationTest extends IntegrationTestBase {

    private static final String MATERIALS = "/api/v1/materials";

    private static Map<String, Object> filament(String name, String qrCode) {
        return Map.of(
                "kind", "FILAMENT",
                "name", name,
                "material", "PETG",
                "colorHex", "#0a2ca5",
                "quantity", 220,
                "minQuantity", 300,
                "location", "AMS P-04",
                "qrCode", qrCode,
                "purchasePricePerUnit", 0.089);
    }

    private static Map<String, Object> accessory(String name) {
        return Map.of("kind", "ACCESSORY", "name", name, "category", "Akcesoria do breloków",
                "quantity", 37, "minQuantity", 50);
    }

    @Test
    void createsMaterialsOfBothKindsPolymorphically() throws Exception {
        postAs(OWNER, MATERIALS, filament("PETG niebieski", "QR-1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("FILAMENT"))
                .andExpect(jsonPath("$.unit").value("g"))
                .andExpect(jsonPath("$.colorHex").value("#0A2CA5"))
                .andExpect(jsonPath("$.low").value(true));

        postAs(WAREHOUSE, MATERIALS, accessory("Kółko 25 mm"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("ACCESSORY"))
                .andExpect(jsonPath("$.unit").value("szt."))
                .andExpect(jsonPath("$.category").value("Akcesoria do breloków"));

        getAs(WAREHOUSE, MATERIALS + "/low").andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void purchasePriceIsVisibleOnlyToManagement() throws Exception {
        long id = idFrom(postAs(OWNER, MATERIALS, filament("PETG niebieski", "QR-2")));

        getAs(OWNER, MATERIALS + "/" + id).andExpect(jsonPath("$.purchasePricePerUnit").value(0.089));
        getAs(WAREHOUSE, MATERIALS + "/" + id).andExpect(jsonPath("$.purchasePricePerUnit").doesNotExist());
    }

    @Test
    void warehouseCannotChangePurchasePrice() throws Exception {
        long id = idFrom(postAs(OWNER, MATERIALS, filament("PETG niebieski", "QR-3")));
        Map<String, Object> cheaper = new java.util.HashMap<>(filament("PETG niebieski", "QR-3"));
        cheaper.put("purchasePricePerUnit", 0.01);

        putAs(WAREHOUSE, MATERIALS + "/" + id, cheaper).andExpect(status().isOk());

        getAs(OWNER, MATERIALS + "/" + id).andExpect(jsonPath("$.purchasePricePerUnit").value(0.089));
    }

    @Test
    void salesCannotSeeProductionWarehouse() throws Exception {
        getAs(SALES, MATERIALS).andExpect(status().isForbidden());
        postAs(SALES, MATERIALS, accessory("Magnes")).andExpect(status().isForbidden());
    }

    @Test
    void requestsWithoutTokenAreRejected() throws Exception {
        mvc.perform(get(MATERIALS)).andExpect(status().isUnauthorized());
    }

    @Test
    void cannotUpdateFilamentWithAccessoryData() throws Exception {
        long id = idFrom(postAs(OWNER, MATERIALS, filament("PETG niebieski", "QR-4")));

        putAs(OWNER, MATERIALS + "/" + id, accessory("Kółko"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ten materiał nie jest akcesorium"));
    }

    @Test
    void validationErrorsListFields() throws Exception {
        postAs(OWNER, MATERIALS, Map.of("kind", "ACCESSORY", "name", "", "quantity", -1, "minQuantity", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }

    @Test
    void restockAndCountUpdateQuantity() throws Exception {
        long id = idFrom(postAs(WAREHOUSE, MATERIALS, accessory("Kółko 25 mm")));

        postAs(WAREHOUSE, MATERIALS + "/" + id + "/restock", Map.of("amount", 100))
                .andExpect(jsonPath("$.quantity").value(137))
                .andExpect(jsonPath("$.low").value(false));
        postAs(WAREHOUSE, MATERIALS + "/" + id + "/count", Map.of("amount", 130))
                .andExpect(jsonPath("$.quantity").value(130));
        postAs(WAREHOUSE, MATERIALS + "/" + id + "/restock", Map.of("amount", 1.5))
                .andExpect(status().isConflict());
    }

    @Test
    void softDeleteRestoreAndHardDelete() throws Exception {
        long id = idFrom(postAs(OWNER, MATERIALS, accessory("Magnes 6x3")));

        deleteAs(OWNER, MATERIALS + "/" + id + "/permanent")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Najpierw przenieś rekord do kosza"));

        deleteAs(MANAGER, MATERIALS + "/" + id).andExpect(status().isNoContent());
        getAs(MANAGER, MATERIALS).andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
        getAs(MANAGER, MATERIALS + "/" + id).andExpect(status().isNotFound());
        getAs(MANAGER, MATERIALS + "/trash").andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());

        postAs(MANAGER, MATERIALS + "/" + id + "/restore", "").andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedAt").doesNotExist());
        deleteAs(MANAGER, MATERIALS + "/" + id).andExpect(status().isNoContent());

        deleteAs(MANAGER, MATERIALS + "/" + id + "/permanent").andExpect(status().isForbidden());
        deleteAs(OWNER, MATERIALS + "/" + id + "/permanent").andExpect(status().isNoContent());
        getAs(MANAGER, MATERIALS + "/trash").andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
    }

    @Test
    void warehouseCannotUseTrash() throws Exception {
        long id = idFrom(postAs(WAREHOUSE, MATERIALS, accessory("Magnes")));

        deleteAs(WAREHOUSE, MATERIALS + "/" + id).andExpect(status().isForbidden());
        getAs(WAREHOUSE, MATERIALS + "/trash").andExpect(status().isForbidden());
    }

    @Test
    void productsKeepUniqueSku() throws Exception {
        Map<String, Object> product = Map.of("sku", "brl-logo", "name", "Brelok z logo", "price", 15,
                "quantity", 12, "minQuantity", 10);

        postAs(WAREHOUSE, "/api/v1/products", product)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("BRL-LOGO"))
                .andExpect(jsonPath("$.availability").value("IN_STOCK"));
        postAs(WAREHOUSE, "/api/v1/products", product).andExpect(status().isConflict());
        getAs(SALES, "/api/v1/products").andExpect(status().isOk());
    }
}
