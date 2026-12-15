package pl.warstwa.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import pl.warstwa.app.domain.ProductCategory;
import pl.warstwa.app.domain.ProductItem;
import pl.warstwa.app.domain.ProductListing;
import pl.warstwa.app.domain.ProductPersonalization;

@Entity(tableName = "products")
public class ProductEntity {

    @PrimaryKey
    public long id;
    public String sku;
    public String name;
    public String nameEn;
    public String price;
    public String quantity;
    public String minQuantity;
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
    public String personalizationSurcharge;
    public String imageIdsCsv;

    public ProductItem toDomain() {
        ProductCategory cat = ProductCategory.OTHER;
        if (category != null) {
            try {
                cat = ProductCategory.valueOf(category);
            } catch (IllegalArgumentException ignored) {
            }
        }
        ProductListing listing = new ProductListing(
                cat,
                description,
                descriptionEn,
                material,
                color,
                featured,
                leadTimeDays > 0 ? leadTimeDays : ProductListing.DEFAULT_LEAD_TIME_DAYS
        );
        ProductPersonalization personalization = personalizationMaxLength > 0
                ? new ProductPersonalization(
                        personalizationLabel,
                        personalizationLabelEn,
                        personalizationMaxLength,
                        personalizationRequired,
                        toDecimal(personalizationSurcharge))
                : ProductPersonalization.NONE;

        return new ProductItem(
                id,
                sku,
                name,
                nameEn,
                toDecimal(price),
                toDecimal(quantity),
                toDecimal(minQuantity),
                low,
                availability,
                location,
                listing,
                personalization,
                parseIds(imageIdsCsv)
        );
    }

    private static BigDecimal toDecimal(String raw) {
        return raw == null ? BigDecimal.ZERO : new BigDecimal(raw);
    }

    private static List<Long> parseIds(String csv) {
        List<Long> result = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return result;
        }
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(Long.parseLong(trimmed));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return result;
    }
}