package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.data.local.entity.ProductEntity;

public final class ProductDto {

    public long id;
    public String sku;
    public String name;
    public String nameEn;
    public BigDecimal price;
    public BigDecimal quantity;
    public BigDecimal minQuantity;
    public boolean low;
    public String availability;
    public String location;
    public String category;
    public String description;
    public String descriptionEn;
    public String material;
    public String color;
    public boolean featured;
    public int leadTimeDays;
    public String personalizationLabel;
    public String personalizationLabelEn;
    public int personalizationMaxLength;
    public boolean personalizationRequired;
    public BigDecimal personalizationSurcharge;
    public List<Long> imageIds;

    public ProductEntity toEntity() {
        ProductEntity entity = new ProductEntity();
        entity.id = id;
        entity.sku = sku;
        entity.name = name;
        entity.nameEn = nameEn;
        entity.price = price != null ? price.toPlainString() : "0";
        entity.quantity = quantity != null ? quantity.toPlainString() : "0";
        entity.minQuantity = minQuantity != null ? minQuantity.toPlainString() : "0";
        entity.low = low;
        entity.availability = availability;
        entity.location = location;
        entity.category = category;
        entity.description = description;
        entity.descriptionEn = descriptionEn;
        entity.material = material;
        entity.color = color;
        entity.featured = featured;
        entity.leadTimeDays = leadTimeDays;
        entity.personalizationLabel = personalizationLabel;
        entity.personalizationLabelEn = personalizationLabelEn;
        entity.personalizationMaxLength = personalizationMaxLength;
        entity.personalizationRequired = personalizationRequired;
        entity.personalizationSurcharge = personalizationSurcharge != null
                ? personalizationSurcharge.toPlainString() : "0";
        entity.imageIdsCsv = (imageIds == null || imageIds.isEmpty())
                ? ""
                : imageIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return entity;
    }
}