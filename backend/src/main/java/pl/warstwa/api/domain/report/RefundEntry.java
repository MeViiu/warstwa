package pl.warstwa.api.domain.report;

import java.math.BigDecimal;
import java.time.Instant;

/** Zwrot w raporcie: pieniądze, które wróciły do klienta. */
public record RefundEntry(Instant at, String number, BigDecimal amount, String reason, boolean online) {
}
