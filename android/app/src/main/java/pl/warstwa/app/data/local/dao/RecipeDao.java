package pl.warstwa.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;
import pl.warstwa.app.data.local.entity.RecipeWithItems;

@Dao
public interface RecipeDao {

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY productName COLLATE NOCASE ASC")
    LiveData<List<RecipeWithItems>> observeAll();

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY productName COLLATE NOCASE ASC")
    List<RecipeWithItems> getAllSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertRecipes(List<RecipeEntity> recipes);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertItems(List<RecipeItemEntity> items);

    @Query("DELETE FROM recipe_items")
    void clearItems();

    @Query("DELETE FROM recipes")
    void clearRecipes();

    @Transaction
    default void replaceAll(List<RecipeEntity> recipes, List<RecipeItemEntity> items) {
        clearItems();
        clearRecipes();
        insertRecipes(recipes);
        insertItems(items);
    }
}