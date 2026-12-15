package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;

public final class RecipeDto {

    public long id;
    public long productId;
    public String productName;
    public int maxUnits;
    public String bottleneck;
    public List<Item> items;

    public static final class Item {
        public long materialId;
        public String materialName;
        public BigDecimal quantityPerUnit;
        public String unit;
    }

    public RecipeEntity toEntity() {
        RecipeEntity entity = new RecipeEntity();
        entity.id = id;
        entity.productId = productId;
        entity.productName = productName != null ? productName : "";
        entity.maxUnits = maxUnits;
        entity.bottleneck = bottleneck != null ? bottleneck : "—";
        return entity;
    }

    public List<RecipeItemEntity> toItemEntities() {
        List<RecipeItemEntity> result = new ArrayList<>();
        if (items == null) {
            return result;
        }
        for (Item item : items) {
            RecipeItemEntity entity = new RecipeItemEntity();
            entity.recipeId = id;
            entity.materialId = item.materialId;
            entity.materialName = item.materialName != null ? item.materialName : "";
            entity.quantityPerUnit = item.quantityPerUnit != null ? item.quantityPerUnit.stripTrailingZeros().toPlainString() : "0";
            entity.unit = item.unit != null ? item.unit : "";
            result.add(entity);
        }
        return result;
    }
}