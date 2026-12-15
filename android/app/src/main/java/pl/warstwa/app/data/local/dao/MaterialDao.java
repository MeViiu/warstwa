package pl.warstwa.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

import pl.warstwa.app.data.local.entity.MaterialEntity;

@Dao
public interface MaterialDao {

    @Query("SELECT * FROM materials ORDER BY name COLLATE NOCASE ASC")
    LiveData<List<MaterialEntity>> observeAll();

    @Query("SELECT * FROM materials ORDER BY name COLLATE NOCASE ASC")
    List<MaterialEntity> getAllSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<MaterialEntity> items);

    @Query("DELETE FROM materials")
    void clear();

    @Transaction
    default void replaceAll(List<MaterialEntity> items) {
        clear();
        insertAll(items);
    }
}