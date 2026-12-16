package pl.warstwa.app.data.local.entity;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class RecipeWithItems {

    @Embedded
    public RecipeEntity recipe;

    @Relation(parentColumn = "id", entityColumn = "recipeId")
    public List<RecipeItemEntity> items = Collections.emptyList();

    public String ingredientsSummary() {
        if (items == null || items.isEmpty()) {
            return "—";
        }
        return items.stream()
                .map(item -> item.materialName + " (" + item.quantityPerUnit + " " + item.unit + ")")
                .collect(Collectors.joining(", "));
    }
}