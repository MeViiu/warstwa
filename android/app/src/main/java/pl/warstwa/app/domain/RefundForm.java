package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.RefundRequest;

/** Formularz zwrotu z tymi samymi regułami co serwer: kwota do dwóch miejsc, nie więcej niż zostało, i powód. */
public final class RefundForm {

    public static final int MAX_REASON = 300;

    private final String amount;
    private final String reason;
    private final boolean cancel;
    private final BigDecimal refundable;

    public RefundForm(String amount, String reason, boolean cancel, BigDecimal refundable) {
        this.amount = amount == null ? "" : amount.trim();
        this.reason = reason == null ? "" : reason.trim();
        this.cancel = cancel;
        this.refundable = refundable == null ? BigDecimal.ZERO : refundable;
    }

    public Optional<String> validate() {
        BigDecimal value = Numbers.parseDecimal(amount);
        if (value == null || value.signum() <= 0) {
            return Optional.of("Podaj kwotę zwrotu większą od zera");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            return Optional.of("Kwota może mieć najwyżej dwa miejsca po przecinku");
        }
        if (value.compareTo(refundable) > 0) {
            return Optional.of("Do zwrotu zostało najwyżej " + Numbers.formatMoney(refundable) + " zł");
        }
        if (reason.isEmpty()) {
            return Optional.of("Podaj powód zwrotu: zobaczy go klient w mailu");
        }
        if (reason.length() > MAX_REASON) {
            return Optional.of("Powód może mieć najwyżej " + MAX_REASON + " znaków");
        }
        return Optional.empty();
    }

    public RefundRequest toRequest() {
        return new RefundRequest(Numbers.parseDecimal(amount), reason, cancel);
    }
}
