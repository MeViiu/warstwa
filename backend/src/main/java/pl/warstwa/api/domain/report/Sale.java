package pl.warstwa.api.domain.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Jedna wpłata klienta w raporcie: opłacone zamówienie albo zlecenie druku.
 *
 * @param at       kiedy wpłynęły pieniądze
 * @param amount   zapłacona kwota (po rabacie, z dostawą)
 * @param discount rabat, null gdy go nie było
 * @param online   czy zapłacono online (inaczej pracownik oznaczył zamówienie jako opłacone)
 */
public record Sale(Instant at, SaleChannel channel, String number, String customer, BigDecimal amount,
                   BigDecimal discount, String discountCode, boolean online, List<SoldItem> items) {

    /** Sprzedana pozycja; {@code value} to wartość przed rabatem. */
    public record SoldItem(String name, int quantity, BigDecimal value) {
    }
}
