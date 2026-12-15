package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

import pl.warstwa.app.data.local.entity.MaterialEntity;

public final class MaterialDto {

    public long id;
    public String kind;
    public String name;
    public BigDecimal quantity;
    public BigDecimal minQuantity;
    public String unit;
    public boolean low;
    public String location;
    public String material;
    public String colorHex;
    public String category;

    public MaterialEntity toEntity() {
        MaterialEntity entity = new MaterialEntity();
        entity.id = id;
        entity.kind = kind;
        entity.name = name;
        entity.quantity = quantity != null ? quantity.toPlainString() : "0";
        entity.minQuantity = minQuantity != null ? minQuantity.toPlainString() : "0";
        entity.unit = unit != null ? unit : ("FILAMENT".equals(kind) ? "g" : "szt.");
        entity.low = low;
        entity.location = location;
        entity.material = material;
        entity.colorHex = colorHex;
        entity.category = category;
        return entity;
    }
}