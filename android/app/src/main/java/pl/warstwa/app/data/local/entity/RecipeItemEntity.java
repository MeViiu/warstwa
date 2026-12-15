package pl.warstwa.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "recipe_items",
        foreignKeys = @ForeignKey(
                entity = RecipeEntity.class,
                parentColumns = "id",
                childColumns = "recipeId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("recipeId")
)
public class RecipeItemEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long recipeId;
    public long materialId;
    public String materialName;
    public String quantityPerUnit;
    public String unit;
}