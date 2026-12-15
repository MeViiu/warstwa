package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import pl.warstwa.app.domain.Numbers;

public record DiscountDto(
        long id,
        String code,
        String description,
        String type,
        BigDecimal value,
        String scope,
        BigDecimal minOrderValue,
        Integer maxUses,
        int usedCount,
        String validFrom,
        String validUntil,
        boolean active
) {
    public String valueLabel() {
        if (value == null) {
            return "";
        }
        if ("AMOUNT".equals(type)) {
            return Numbers.formatMoney(value) + " zł";
        }
        return Numbers.formatQuantity(value) + "%";
    }

    public String conditionsLabel() {
        List<String> parts = new ArrayList<>();
        if ("SHOP".equals(scope)) {
            parts.add("sklep");
        } else if ("PRINT".equals(scope)) {
            parts.add("druk z pliku");
        } else {
            parts.add("sklep i druk");
        }
        if (minOrderValue != null && minOrderValue.signum() > 0) {
            parts.add("od " + Numbers.formatMoney(minOrderValue) + " zł");
        }
        if (validFrom != null && !validFrom.isBlank()) {
            parts.add("od " + validFrom);
        }
        if (validUntil != null && !validUntil.isBlank()) {
            parts.add("do " + validUntil);
        }
        return String.join(" · ", parts);
    }

    public String usageLabel() {
        if (maxUses != null) {
            return "Użyto " + usedCount + " z " + maxUses;
        }
        return "Użyto " + usedCount + " razy";
    }
}