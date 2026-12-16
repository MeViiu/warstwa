package pl.warstwa.app.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import pl.warstwa.app.data.local.dao.MaterialDao;
import pl.warstwa.app.data.local.dao.ProductDao;
import pl.warstwa.app.data.local.dao.RecipeDao;
import pl.warstwa.app.data.local.entity.MaterialEntity;
import pl.warstwa.app.data.local.entity.ProductEntity;
import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;

@Database(
        entities = {
                MaterialEntity.class,
                ProductEntity.class,
                RecipeEntity.class,
                RecipeItemEntity.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract MaterialDao materialDao();

    public abstract ProductDao productDao();

    public abstract RecipeDao recipeDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "warstwa_cache.db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}