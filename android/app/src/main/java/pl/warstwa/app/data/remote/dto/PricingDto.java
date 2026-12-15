package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Map;

public record PricingDto(
        Map<String, BigDecimal> pricePerKg,
        BigDecimal energyPricePerKwh,
        int printerPowerWatts,
        BigDecimal machineRatePerHour,
        BigDecimal labourRatePerHour,
        int labourMinutesPerOrder,
        BigDecimal marginPercent,
        BigDecimal minimumPrice,
        BigDecimal gramsPerHour,
        BigDecimal wastePercent,
        int buildX,
        int buildY,
        int buildZ,
        Map<String, BigDecimal> shippingPrices,
        BigDecimal freeShippingFrom,
        int printerCount
) {
}