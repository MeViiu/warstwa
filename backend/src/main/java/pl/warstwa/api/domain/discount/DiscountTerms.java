package pl.warstwa.api.domain.discount;

import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Warunki kodu rabatowego.
 *
 * @param minOrderValue najmniejsza wartość towaru, od której kod działa (null = bez progu)
 * @param maxUses       ile razy można użyć kodu łącznie (null = bez limitu)
 * @param validFrom     pierwszy dzień ważności (null = od razu)
 * @param validUntil    ostatni dzień ważności (null = bezterminowo)
 */
public record DiscountTerms(String code, String description, DiscountType type, BigDecimal value, DiscountScope scope,
                            BigDecimal minOrderValue, Integer maxUses, LocalDate validFrom, LocalDate validUntil,
                            boolean active) {

    public static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(90);
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9-]{2,29}");

    public DiscountTerms {
        code = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(code).matches()) {
            throw new InvalidOperationException("Kod: 3–30 znaków, wielkie litery, cyfry i myślnik, np. LATO-10");
        }
        description = description == null || description.isBlank() ? null : description.trim();
        if (description != null && description.length() > 120) {
            throw new InvalidOperationException("Opis kodu może mieć najwyżej 120 znaków");
        }
        if (type == null) {
            throw new InvalidOperationException("Wybierz rodzaj rabatu");
        }
        if (value == null || value.signum() <= 0) {
            throw new InvalidOperationException("Wartość rabatu musi być większa od zera");
        }
        if (type == DiscountType.PERCENT && value.compareTo(MAX_PERCENT) > 0) {
            throw new InvalidOperationException("Rabat procentowy może wynosić najwyżej " + MAX_PERCENT + "%");
        }
        scope = scope == null ? DiscountScope.ALL : scope;
        if (minOrderValue != null && minOrderValue.signum() < 0) {
            throw new InvalidOperationException("Minimalna wartość zamówienia nie może być ujemna");
        }
        if (maxUses != null && maxUses < 1) {
            throw new InvalidOperationException("Limit użyć musi wynosić co najmniej 1");
        }
        if (validFrom != null && validUntil != null && validUntil.isBefore(validFrom)) {
            throw new InvalidOperationException("Data końca ważności jest wcześniejsza niż data początku");
        }
    }
}
