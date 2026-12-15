package pl.warstwa.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.math.BigDecimal;

import pl.warstwa.app.domain.MaterialItem;

@Entity(tableName = "materials")
public class MaterialEntity {

    @PrimaryKey
    public long id;
    public String kind;
    public String name;
    public String quantity;
    public String minQuantity;
    public String unit;
    public boolean low;
    public String location;
    public String material;
    public String colorHex;
    public String category;

    public MaterialItem toDomain() {
        return new MaterialItem(
                id,
                kind,
                name,
                toDecimal(quantity),
                toDecimal(minQuantity),
                unit,
                low,
                location,
                material,
                colorHex,
                category
        );
    }

    private static BigDecimal toDecimal(String raw) {
        return raw == null ? BigDecimal.ZERO : new BigDecimal(raw);
    }
}