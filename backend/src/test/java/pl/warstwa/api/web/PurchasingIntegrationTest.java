package pl.warstwa.api.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.IntegrationTestBase;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;
import static pl.warstwa.api.domain.employee.Role.WAREHOUSE;

class PurchasingIntegrationTest extends IntegrationTestBase {

    private long goldId;
    private long supplierId;

    @BeforeEach
    void stock() throws Exception {
        goldId = idFrom(postAs(OWNER, "/api/v1/materials", Map.of("kind", "FILAMENT", "name", "PLA złoty",
                "material", "PLA", "colorHex", "#C9A227", "quantity", 48, "minQuantity", 300,
                "purchasePricePerUnit", 0.09)));
        postAs(OWNER, "/api/v1/materials", Map.of("kind", "ACCESSORY", "name", "Magnes", "quantity", 120, "minQuantity", 40));
        supplierId = idFrom(postAs(WAREHOUSE, "/api/v1/suppliers", Map.of("name", "Dostawca filamentów",
                "email", "filamenty@example.com")).andExpect(status().isCreated()));
    }

    @Test
    void suggestionsListOnlyMaterialsBelowThreshold() throws Exception {
        getAs(WAREHOUSE, "/api/v1/purchase-orders/suggestions")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].materialName").value("PLA złoty"))
                .andExpect(jsonPath("$[0].suggestedQuantity").value(552));
    }

    @Test
    void fullDeliveryCycleRestocksMaterial() throws Exception {
        long orderId = idFrom(postAs(WAREHOUSE, "/api/v1/purchase-orders/from-suggestions", Map.of("supplierId", supplierId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.startsWith("Z-")))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.lines[0].quantity").value(552))
                .andExpect(jsonPath("$.lines[0].unitPrice").doesNotExist()));

        getAs(OWNER, "/api/v1/purchase-orders/" + orderId).andExpect(jsonPath("$.lines[0].unitPrice").value(0.09));

        patchAs(MANAGER, "/api/v1/purchase-orders/" + orderId + "/status", Map.of("status", "ORDERED"))
                .andExpect(jsonPath("$.status").value("ORDERED"))
                .andExpect(jsonPath("$.orderedAt").isNotEmpty());
        getAs(OWNER, "/api/v1/dashboard").andExpect(jsonPath("$.alerts[?(@.type == 'DELIVERY_PENDING')]").isNotEmpty());

        patchAs(WAREHOUSE, "/api/v1/purchase-orders/" + orderId + "/status", Map.of("status", "RECEIVED"))
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.receivedBy").value("warehouse"));

        getAs(OWNER, "/api/v1/materials/" + goldId).andExpect(jsonPath("$.quantity").value(600));
        getAs(WAREHOUSE, "/api/v1/purchase-orders/suggestions").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void manualDraftAndRules() throws Exception {
        long orderId = idFrom(postAs(OWNER, "/api/v1/purchase-orders", Map.of("supplierId", supplierId,
                "lines", List.of(Map.of("materialId", goldId, "quantity", 1000, "unitPrice", 0.08)))));

        patchAs(OWNER, "/api/v1/purchase-orders/" + orderId + "/status", Map.of("status", "RECEIVED"))
                .andExpect(status().isConflict());
        patchAs(OWNER, "/api/v1/purchase-orders/" + orderId + "/status", Map.of("status", "CANCELLED"))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        getAs(OWNER, "/api/v1/materials/" + goldId).andExpect(jsonPath("$.quantity").value(48));
    }

    @Test
    void salesAndOperatorCannotPurchase() throws Exception {
        getAs(SALES, "/api/v1/purchase-orders").andExpect(status().isForbidden());
        postAs(OPERATOR, "/api/v1/suppliers", Map.of("name", "X")).andExpect(status().isForbidden());
    }

    @Test
    void supplierWithOrdersCannotBeDeletedPermanently() throws Exception {
        postAs(OWNER, "/api/v1/purchase-orders/from-suggestions", Map.of("supplierId", supplierId));

        deleteAs(OWNER, "/api/v1/suppliers/" + supplierId).andExpect(status().isNoContent());
        deleteAs(OWNER, "/api/v1/suppliers/" + supplierId + "/permanent").andExpect(status().isConflict());
    }

    @Test
    void dashboardDependsOnRole() throws Exception {
        getAs(OWNER, "/api/v1/dashboard")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lowMaterials").value(1))
                .andExpect(jsonPath("$.salesToday").value(0))
                .andExpect(jsonPath("$.alerts[?(@.type == 'MATERIAL_LOW')].message").value("Mało: PLA złoty (48 g, próg 300 g)"));
        getAs(SALES, "/api/v1/dashboard")
                .andExpect(jsonPath("$.lowMaterials").doesNotExist())
                .andExpect(jsonPath("$.printersTotal").doesNotExist())
                .andExpect(jsonPath("$.ordersToHandle").value(0));
        getAs(OPERATOR, "/api/v1/dashboard")
                .andExpect(jsonPath("$.salesToday").doesNotExist())
                .andExpect(jsonPath("$.lowMaterials").value(1));
    }

    @Test
    void dashboardRequiresLogin() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized());
    }
}
