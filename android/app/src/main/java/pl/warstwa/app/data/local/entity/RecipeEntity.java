package pl.warstwa.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "recipes")
public class RecipeEntity {

    @PrimaryKey
    public long id;
    public long productId;
    public String productName;
    public int maxUnits;
    public String bottleneck;
}