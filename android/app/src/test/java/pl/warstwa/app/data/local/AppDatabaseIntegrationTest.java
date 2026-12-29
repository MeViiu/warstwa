package pl.warstwa.app.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.data.local.entity.MaterialEntity;
import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.data.local.entity.ProductEntity;
import pl.warstwa.app.data.remote.dto.MaterialDto;
import pl.warstwa.app.data.remote.dto.ProductDto;
import pl.warstwa.app.domain.ProductCategory;
import pl.warstwa.app.domain.ProductItem;

/** Test integracyjny prawdziwej bazy Room (SQLite w pamięci) uruchamiany przez Robolectric. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppDatabaseIntegrationTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private AppDatabase database;

    @Before
    public void openDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
    }

    @After
    public void closeDatabase() {
        database.close();
    }

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private static MaterialEntity material(long id, String name, String quantity) {
        MaterialDto dto = new MaterialDto();
        dto.id = id;
        dto.kind = "FILAMENT";
        dto.name = name;
        dto.quantity = new BigDecimal(quantity);
        return dto.toEntity();
    }

    @Test
    public void replaceAllSwapsCacheAndKeepsDecimalPrecision() {
        database.materialDao().replaceAll(Arrays.asList(material(1, "PLA czarny", "3740.50"), material(2, "ABS", "10")));
        database.materialDao().replaceAll(Collections.singletonList(material(3, "PETG", "220.25")));

        List<MaterialEntity> cached = latest(database.materialDao().observeAll());

        assertEquals(1, cached.size());
        assertEquals("PETG", cached.get(0).name);
        assertEquals(new BigDecimal("220.25"), cached.get(0).toDomain().getQuantity());
    }

    @Test
    public void productCacheKeepsEnglishNamePhotosAndPersonalization() {
        ProductDto dto = new ProductDto();
        dto.id = 3;
        dto.sku = "BRL-LOGO";
        dto.name = "Brelok z logo";
        dto.nameEn = "Logo Keyring";
        dto.price = new BigDecimal("15.00");
        dto.category = "KEYRINGS";
        dto.personalizationLabel = "Imię na breloku";
        dto.personalizationMaxLength = 12;
        dto.personalizationRequired = true;
        dto.personalizationSurcharge = new BigDecimal("3.00");
        dto.imageIds = Arrays.asList(11L, 12L);
        database.productDao().replaceAll(Collections.singletonList(dto.toEntity()));

        ProductItem product = latest(database.productDao().observeAll()).get(0).toDomain();

        assertEquals("Logo Keyring", product.getNameEn());
        assertEquals(ProductCategory.KEYRINGS, product.getListing().category());
        assertEquals(Arrays.asList(11L, 12L), product.getImageIds());
        assertEquals(new BigDecimal("15.00"), product.getPrice());
        assertTrue(product.getPersonalization().required());
        assertEquals(12, product.getPersonalization().maxLength());
    }

    @Test
    public void recipeIsLoadedWithItsIngredients() {
        RecipeEntity recipe = new RecipeEntity();
        recipe.id = 7;
        recipe.productName = "Brelok z logo";
        recipe.maxUnits = 37;
        recipe.bottleneck = "Kółko 25 mm";
        RecipeItemEntity pla = item(7, "PLA czarny", "9", "g");
        RecipeItemEntity ring = item(7, "Kółko 25 mm", "1", "szt.");

        database.recipeDao().replaceAll(Collections.singletonList(recipe), Arrays.asList(pla, ring));

        List<RecipeWithItems> recipes = latest(database.recipeDao().observeAll());
        assertEquals(1, recipes.size());
        assertEquals(2, recipes.get(0).items.size());
        assertEquals("PLA czarny (9 g), Kółko 25 mm (1 szt.)", recipes.get(0).ingredientsSummary());
    }

    private static RecipeItemEntity item(long recipeId, String name, String amount, String unit) {
        RecipeItemEntity item = new RecipeItemEntity();
        item.recipeId = recipeId;
        item.materialName = name;
        item.quantityPerUnit = amount;
        item.unit = unit;
        return item;
    }
}
