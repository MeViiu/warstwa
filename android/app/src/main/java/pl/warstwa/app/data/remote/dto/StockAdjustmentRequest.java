package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record StockAdjustmentRequest(BigDecimal delta, String reason) {
}