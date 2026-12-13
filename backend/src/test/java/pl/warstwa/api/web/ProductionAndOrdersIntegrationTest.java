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

class ProductionAndOrdersIntegrationTest extends IntegrationTestBase {

    private long plaId;
    private long ringId;
    private long keyringId;

    @BeforeEach
    void createStock() throws Exception {
        plaId = idFrom(postAs(OWNER, "/api/v1/materials", Map.of("kind", "FILAMENT", "name", "PLA czarny",
                "material", "PLA", "colorHex", "#000000", "quantity", 3740, "minQuantity", 500)));
        ringId = idFrom(postAs(OWNER, "/api/v1/materials", Map.of("kind", "ACCESSORY", "name", "Kółko 25 mm",
                "quantity", 37, "minQuantity", 50)));
        keyringId = idFrom(postAs(OWNER, "/api/v1/products", Map.of("sku", "BRL", "name", "Brelok z logo",
                "price", 15, "quantity", 12, "minQuantity", 10)));
    }

    private long createRecipe() throws Exception {
        return idFrom(postAs(MANAGER, "/api/v1/recipes", Map.of("productId", keyringId, "lines", List.of(
                Map.of("materialId", plaId, "amountPerUnit", 9),
                Map.of("materialId", ringId, "amountPerUnit", 1)))));
    }

    @Test
    void recipeShowsCapacityAndBottleneck() throws Exception {
        long recipeId = createRecipe();

        getAs(OPERATOR, "/api/v1/recipes/" + recipeId)
                .andExpect(jsonPath("$.productName").value("Brelok z logo"))
                .andExpect(jsonPath("$.maxUnits").value(37))
                .andExpect(jsonPath("$.bottleneck").value("Kółko 25 mm"))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void productionMovesStockBetweenWarehouses() throws Exception {
        long recipeId = createRecipe();

        postAs(OPERATOR, "/api/v1/recipes/" + recipeId + "/produce", Map.of("units", 10))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.units").value(10))
                .andExpect(jsonPath("$.performedBy").value("operator"));

        getAs(OWNER, "/api/v1/materials/" + plaId).andExpect(jsonPath("$.quantity").value(3650));
        getAs(OWNER, "/api/v1/materials/" + ringId).andExpect(jsonPath("$.quantity").value(27));
        getAs(OWNER, "/api/v1/products/" + keyringId).andExpect(jsonPath("$.quantity").value(22));
    }

    @Test
    void cannotProduceMoreThanMaterialsAllow() throws Exception {
        long recipeId = createRecipe();

        postAs(OPERATOR, "/api/v1/recipes/" + recipeId + "/produce", Map.of("units", 38))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Za mało: Kółko 25 mm (potrzeba 38 szt., dostępne 37 szt.)"));
    }

    @Test
    void operatorCannotEditRecipesAndSalesCannotProduce() throws Exception {
        long recipeId = createRecipe();

        putAs(OPERATOR, "/api/v1/recipes/" + recipeId, Map.of("productId", keyringId,
                "lines", List.of(Map.of("materialId", plaId, "amountPerUnit", 5)))).andExpect(status().isForbidden());
        postAs(SALES, "/api/v1/recipes/" + recipeId + "/produce", Map.of("units", 1)).andExpect(status().isForbidden());
    }

    @Test
    void recipeCanBeEdited() throws Exception {
        long recipeId = createRecipe();

        putAs(MANAGER, "/api/v1/recipes/" + recipeId, Map.of("productId", keyringId,
                "lines", List.of(Map.of("materialId", plaId, "amountPerUnit", 10))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.maxUnits").value(374));
    }

    @Test
    void materialUsedInRecipeCannotBeDeletedPermanently() throws Exception {
        createRecipe();

        deleteAs(OWNER, "/api/v1/materials/" + ringId).andExpect(status().isNoContent());
        deleteAs(OWNER, "/api/v1/materials/" + ringId + "/permanent")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Materiał Kółko 25 mm jest używany w recepturze. Najpierw usuń go z receptury."));
        deleteAs(OWNER, "/api/v1/products/" + keyringId).andExpect(status().isNoContent());
        deleteAs(OWNER, "/api/v1/products/" + keyringId + "/permanent").andExpect(status().isConflict());
    }

    @Test
    void orderTakesStockAndCancellationReturnsIt() throws Exception {
        long orderId = idFrom(postAs(SALES, "/api/v1/orders", Map.of("customerName", "Anna Nowak",
                "customerEmail", "anna@example.com", "lines", List.of(Map.of("productId", keyringId, "quantity", 3))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.total").value(45.0))
                .andExpect(jsonPath("$.number").isNotEmpty()));

        getAs(OWNER, "/api/v1/products/" + keyringId).andExpect(jsonPath("$.quantity").value(9));

        patchAs(SALES, "/api/v1/orders/" + orderId + "/status", Map.of("status", "CANCELLED"))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        getAs(OWNER, "/api/v1/products/" + keyringId).andExpect(jsonPath("$.quantity").value(12));

        patchAs(SALES, "/api/v1/orders/" + orderId + "/status", Map.of("status", "PAID"))
                .andExpect(status().isConflict());
    }

    @Test
    void orderBeyondStockIsRejected() throws Exception {
        postAs(SALES, "/api/v1/orders", Map.of("customerName", "Anna", "customerEmail", "anna@example.com",
                "lines", List.of(Map.of("productId", keyringId, "quantity", 13))))
                .andExpect(status().isConflict());
        postAs(SALES, "/api/v1/orders", Map.of("customerName", "Anna", "customerEmail", "to-nie-email",
                "lines", List.of(Map.of("productId", keyringId, "quantity", 1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void orderDetailsShowStatusHistory() throws Exception {
        long orderId = idFrom(postAs(SALES, "/api/v1/orders", Map.of("customerName", "Anna Nowak",
                "customerEmail", "anna@example.com", "lines", List.of(Map.of("productId", keyringId, "quantity", 1)))));
        patchAs(SALES, "/api/v1/orders/" + orderId + "/status", Map.of("status", "PAID")).andExpect(status().isOk());

        getAs(SALES, "/api/v1/orders/" + orderId)
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[0].fromStatus").doesNotExist())
                .andExpect(jsonPath("$.history[0].toStatus").value("NEW"))
                .andExpect(jsonPath("$.history[0].changedBy").value("sales"))
                .andExpect(jsonPath("$.history[1].fromStatus").value("NEW"))
                .andExpect(jsonPath("$.history[1].toStatus").value("PAID"));
    }

    @Test
    void operatorCannotSeeOrders() throws Exception {
        getAs(OPERATOR, "/api/v1/orders").andExpect(status().isForbidden());
    }

    @Test
    void productInOrderCannotBeDeletedPermanently() throws Exception {
        postAs(SALES, "/api/v1/orders", Map.of("customerName", "Anna Nowak", "customerEmail", "anna@example.com",
                "lines", List.of(Map.of("productId", keyringId, "quantity", 1))));

        deleteAs(OWNER, "/api/v1/products/" + keyringId).andExpect(status().isNoContent());
        deleteAs(OWNER, "/api/v1/products/" + keyringId + "/permanent").andExpect(status().isConflict());
    }
}
