package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record DiscountRequest(
        String code,
        String description,
        String type,
        BigDecimal value,
        String scope,
        BigDecimal minOrderValue,
        Integer maxUses,
        String validFrom,
        String validUntil,
        boolean active
) {
}