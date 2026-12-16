package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record RefundRequest(BigDecimal amount, String reason, boolean cancel) {
}