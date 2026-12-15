package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record SuggestionDto(
        long materialId,
        String materialName,
        String unit,
        BigDecimal inStock,
        BigDecimal minQuantity,
        BigDecimal suggestedQuantity
) {
}