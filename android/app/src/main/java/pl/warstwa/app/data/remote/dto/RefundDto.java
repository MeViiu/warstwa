package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record RefundDto(
        long id,
        BigDecimal amount,
        String reason,
        boolean online,
        boolean cancelled,
        String createdBy,
        String createdAt
) {
}