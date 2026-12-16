package pl.warstwa.app.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.data.local.entity.MaterialEntity;
import pl.warstwa.app.data.local.entity.ProductEntity;
import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.ProductItem;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppDatabaseTest {

    private AppDatabase database;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void replacesAndMapsMaterialsAndProducts() {
        MaterialEntity mat = new MaterialEntity();
        mat.id = 10L;
        mat.kind = MaterialItem.KIND_FILAMENT;
        mat.name = "PLA Czarny";
        mat.quantity = "1500";
        mat.minQuantity = "300";
        mat.unit = "g";
        mat.low = false;
        mat.location = "Półka A";
        mat.material = "PLA";
        mat.colorHex = "#111111";

        database.materialDao().replaceAll(Collections.singletonList(mat));
        List<MaterialEntity> storedMaterials = database.materialDao().getAllSync();
        assertEquals(1, storedMaterials.size());
        MaterialItem domainMat = storedMaterials.get(0).toDomain();
        assertEquals("PLA Czarny", domainMat.getName());
        assertEquals(new BigDecimal("1500"), domainMat.getQuantity());

        ProductEntity prod = new ProductEntity();
        prod.id = 20L;
        prod.sku = "BRL-01";
        prod.name = "Brelok";
        prod.price = "19.99";
        prod.quantity = "5";
        prod.minQuantity = "2";
        prod.low = false;
        prod.availability = "IN_STOCK";
        prod.category = "KEYCHAINS";
        prod.leadTimeDays = 3;
        prod.imageIdsCsv = "101,102";

        database.productDao().replaceAll(Collections.singletonList(prod));
        List<ProductEntity> storedProducts = database.productDao().getAllSync();
        assertEquals(1, storedProducts.size());
        ProductItem domainProd = storedProducts.get(0).toDomain();
        assertEquals("BRL-01", domainProd.getSku());
        assertEquals(Arrays.asList(101L, 102L), domainProd.getImageIds());
    }

    @Test
    public void storesRecipesWithIngredients() {
        RecipeEntity recipe = new RecipeEntity();
        recipe.id = 5L;
        recipe.productId = 20L;
        recipe.productName = "Brelok";
        recipe.maxUnits = 12;
        recipe.bottleneck = "PLA Czarny";

        RecipeItemEntity item = new RecipeItemEntity();
        item.recipeId = 5L;
        item.materialId = 10L;
        item.materialName = "PLA Czarny";
        item.quantityPerUnit = "15";
        item.unit = "g";

        database.recipeDao().replaceAll(
                Collections.singletonList(recipe),
                Collections.singletonList(item)
        );

        List<RecipeWithItems> all = database.recipeDao().getAllSync();
        assertEquals(1, all.size());
        assertEquals("Brelok", all.get(0).recipe.productName);
        assertTrue(all.get(0).ingredientsSummary().contains("PLA Czarny (15 g)"));
    }
}