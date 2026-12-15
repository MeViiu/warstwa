package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record MaterialRequest(
        String kind,
        String name,
        String material,
        String colorHex,
        String category,
        BigDecimal quantity,
        BigDecimal minQuantity,
        String location
) {
}