package pl.warstwa.api.domain.payment;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;

/** Jedna reguła kwoty zwrotu dla płatności, zamówień i zleceń: więcej niż zapłacono zwrócić nie można. */
public final class RefundRule {

    private RefundRule() {
    }

    /** Ile jeszcze można zwrócić z kwoty {@code paid}, gdy zwrócono już {@code refunded} (null = nic). */
    public static BigDecimal remaining(BigDecimal paid, BigDecimal refunded) {
        return paid.subtract(refunded == null ? BigDecimal.ZERO : refunded);
    }

    /**
     * @return łączna kwota zwrotów po dodaniu {@code amount}
     */
    public static BigDecimal add(BigDecimal paid, BigDecimal refunded, BigDecimal amount) {
        BigDecimal left = remaining(paid, refunded);
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidOperationException("Kwota zwrotu musi być większa od zera");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidOperationException("Kwota zwrotu może mieć najwyżej dwa miejsca po przecinku");
        }
        if (amount.compareTo(left) > 0) {
            throw new InvalidOperationException(
                    "Do zwrotu zostało najwyżej " + left.toPlainString().replace('.', ',') + " zł");
        }
        return paid.subtract(left).add(amount);
    }
}
