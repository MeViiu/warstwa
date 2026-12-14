package pl.warstwa.api.application.payment;

import java.math.BigDecimal;

/**
 * @param amount kwota zwrotu; null oznacza wszystko, co jeszcze zostało do zwrotu
 * @param reason powód, który zobaczy klient w mailu
 * @param cancel czy razem ze zwrotem anulować zamówienie (towar wraca na stan, kod rabatowy odzyskuje użycie)
 */
public record RefundCommand(BigDecimal amount, String reason, boolean cancel) {
}
