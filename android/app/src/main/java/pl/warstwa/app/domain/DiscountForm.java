package pl.warstwa.app.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.DiscountRequest;

/** Formularz kodu rabatowego z tymi samymi regułami co na serwerze, żeby błąd było widać od razu. */
public final class DiscountForm {

    public static final String[] TYPES = {"PERCENT", "AMOUNT"};
    public static final String[] TYPE_LABELS = {"Procent (%)", "Kwota (zł)"};
    public static final String[] SCOPES = {"ALL", "SHOP", "PRINT"};
    public static final String[] SCOPE_LABELS = {"Sklep i druk z pliku", "Tylko sklep", "Tylko druk z pliku"};
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9-]{2,29}");
    private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(90);

    private final String code;
    private final String description;
    private final int typeIndex;
    private final String value;
    private final int scopeIndex;
    private final String minOrderValue;
    private final String maxUses;
    private final String validFrom;
    private final String validUntil;
    private final boolean active;

    public DiscountForm(String code, String description, int typeIndex, String value, int scopeIndex,
                        String minOrderValue, String maxUses, String validFrom, String validUntil, boolean active) {
        this.code = trimmed(code).toUpperCase(Locale.ROOT);
        this.description = trimmed(description);
        this.typeIndex = typeIndex;
        this.value = trimmed(value);
        this.scopeIndex = scopeIndex;
        this.minOrderValue = trimmed(minOrderValue);
        this.maxUses = trimmed(maxUses);
        this.validFrom = trimmed(validFrom);
        this.validUntil = trimmed(validUntil);
        this.active = active;
    }

    public static int typeIndexOf(DiscountDto dto) {
        return "AMOUNT".equals(dto.type()) ? 1 : 0;
    }

    public static int scopeIndexOf(DiscountDto dto) {
        for (int i = 0; i < SCOPES.length; i++) {
            if (SCOPES[i].equals(dto.scope())) {
                return i;
            }
        }
        return 0;
    }

    public Optional<String> validate() {
        if (!CODE.matcher(code).matches()) {
            return Optional.of("Kod: 3–30 znaków, wielkie litery, cyfry i myślnik, np. LATO-10");
        }
        BigDecimal amount = Numbers.parseDecimal(value);
        if (amount == null || amount.signum() <= 0) {
            return Optional.of("Podaj wartość rabatu większą od zera");
        }
        if (typeIndex == 0 && amount.compareTo(MAX_PERCENT) > 0) {
            return Optional.of("Rabat procentowy może wynosić najwyżej 90%");
        }
        if (!minOrderValue.isEmpty() && !isNotNegative(Numbers.parseDecimal(minOrderValue))) {
            return Optional.of("Minimalna wartość zamówienia: liczba 0 lub większa");
        }
        if (!maxUses.isEmpty() && (!maxUses.matches("\\d{1,6}") || Integer.parseInt(maxUses) < 1)) {
            return Optional.of("Limit użyć: liczba całkowita od 1");
        }
        LocalDate from;
        LocalDate until;
        try {
            from = validFrom.isEmpty() ? null : LocalDate.parse(validFrom);
            until = validUntil.isEmpty() ? null : LocalDate.parse(validUntil);
        } catch (DateTimeParseException e) {
            return Optional.of("Daty wpisz w formacie RRRR-MM-DD, np. 2026-12-31");
        }
        if (from != null && until != null && until.isBefore(from)) {
            return Optional.of("Data końca jest wcześniejsza niż data początku");
        }
        return Optional.empty();
    }

    public DiscountRequest toRequest() {
        return new DiscountRequest(code, description.isEmpty() ? null : description, TYPES[typeIndex],
                Numbers.parseDecimal(value), SCOPES[scopeIndex],
                minOrderValue.isEmpty() ? null : Numbers.parseDecimal(minOrderValue),
                maxUses.isEmpty() ? null : Integer.valueOf(maxUses),
                validFrom.isEmpty() ? null : validFrom, validUntil.isEmpty() ? null : validUntil, active);
    }

    private static boolean isNotNegative(BigDecimal number) {
        return number != null && number.signum() >= 0;
    }

    private static String trimmed(String text) {
        return text == null ? "" : text.trim();
    }
}
