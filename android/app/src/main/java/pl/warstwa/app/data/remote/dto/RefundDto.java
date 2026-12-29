package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;

public record RefundDto(
        long id,
        BigDecimal amount,
        String reason,
        String method,
        boolean cancelled,
        String createdBy,
        String createdAt
) {
    /** Zwrot przez operatora płatności; w przeciwnym razie pieniądze oddaje pracownia. */
    public boolean online() {
        return "ONLINE".equals(method);
    }
}