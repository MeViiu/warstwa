package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record ProductRequest(
        String sku,
        String name,
        String nameEn,
        BigDecimal price,
        BigDecimal quantity,
        BigDecimal minQuantity,
        String location,
        String category,
        String description,
        String descriptionEn,
        String material,
        String color,
        boolean featured,
        int leadTimeDays,
        String personalizationLabel,
        String personalizationLabelEn,
        int personalizationMaxLength,
        boolean personalizationRequired,
        BigDecimal personalizationSurcharge
) {
}