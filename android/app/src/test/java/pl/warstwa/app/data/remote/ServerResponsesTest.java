package pl.warstwa.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import pl.warstwa.app.data.local.entity.RecipeItemEntity;
import pl.warstwa.app.data.remote.dto.RecipeDto;

/** Sprawdza, że aplikacja czyta odpowiedzi serwera i woła adresy, które serwer naprawdę udostępnia. */
public class ServerResponsesTest {

    private static final String RECIPE = "{\"id\":1,\"productId\":1,\"productName\":\"Brelok z logo\","
            + "\"items\":[{\"materialId\":1,\"materialName\":\"PLA czarny\",\"amountPerUnit\":9.00,\"unit\":\"g\","
            + "\"inStock\":3740.00,\"enoughForUnits\":415}],\"maxUnits\":37,\"bottleneck\":\"Kółko\"}";

    @Test
    public void recipeItemKeepsAmountSentByServer() {
        RecipeDto recipe = new Gson().fromJson(RECIPE, RecipeDto.class);

        List<RecipeItemEntity> items = recipe.toItemEntities();

        assertEquals(1, items.size());
        assertEquals("9", items.get(0).quantityPerUnit);
        assertEquals("g", items.get(0).unit);
    }

    @Test
    public void apiUsesOnlyAddressesProvidedByServer() {
        for (Method method : WarstwaApi.class.getDeclaredMethods()) {
            if (Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            String path = pathOf(method);
            assertTrue(path, path.startsWith("api/v1/"));
            assertTrue(path, !path.contains("/purchasing/") && !path.endsWith("/discounts")
                    && !path.contains("/discounts/"));
        }
    }

    private static String pathOf(Method method) {
        for (java.lang.annotation.Annotation annotation : method.getAnnotations()) {
            try {
                return (String) annotation.annotationType().getMethod("value").invoke(annotation);
            } catch (ReflectiveOperationException | ClassCastException ignored) {
                // adnotacja bez adresu
            }
        }
        return "api/v1/";
    }
}
