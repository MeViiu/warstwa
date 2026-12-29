package pl.warstwa.app.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;

public record StockAdjustmentRequest(@SerializedName("amount") BigDecimal quantity, String note) {
}