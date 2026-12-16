package pl.warstwa.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

import pl.warstwa.app.data.local.entity.ProductEntity;

@Dao
public interface ProductDao {

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    LiveData<List<ProductEntity>> observeAll();

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    List<ProductEntity> getAllSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<ProductEntity> items);

    @Query("DELETE FROM products")
    void clear();

    @Transaction
    default void replaceAll(List<ProductEntity> items) {
        clear();
        insertAll(items);
    }
}