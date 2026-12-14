package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Dane klienta i dostawy podane przy zamówieniu wydruku.
 *
 * @param lockerCode kod paczkomatu, np. WAW01M (tylko przy dostawie do paczkomatu)
 * @param address    adres dostawy w jednej linii (tylko przy kurierze)
 * @param language   język maili do klienta (null = polski)
 */
public record CustomerDetails(String name, String email, String phone, ShippingMethod shippingMethod,
                              String lockerCode, String address, String notes, CustomerLanguage language) {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]{1,64}@[^@\\s]{1,190}\\.[^@\\s]{2,}");
    private static final Pattern LOCKER = Pattern.compile("[A-Z]{3}[0-9]{1,4}[A-Z]{0,3}");
    private static final Pattern PHONE = Pattern.compile("[+0-9 ()-]{6,20}");
    private static final int MAX_NOTES = 1000;

    public CustomerDetails {
        name = trimmed(name);
        email = trimmed(email);
        phone = trimmed(phone);
        notes = trimmed(notes);
        language = CustomerLanguage.orDefault(language);
        if (name == null || name.length() > 120) {
            throw new InvalidOperationException("Podaj imię i nazwisko (do 120 znaków)");
        }
        if (email == null || email.length() > 160 || !EMAIL.matcher(email).matches()) {
            throw new InvalidOperationException("Podaj poprawny adres e-mail");
        }
        if (phone != null && !PHONE.matcher(phone).matches()) {
            throw new InvalidOperationException("Numer telefonu może zawierać tylko cyfry, spacje, +, - i nawiasy");
        }
        if (shippingMethod == null) {
            throw new InvalidOperationException("Wybierz sposób dostawy");
        }
        lockerCode = shippingMethod.needsLocker() ? lockerCode(lockerCode) : null;
        address = shippingMethod.needsAddress() ? address(address) : null;
        if (notes != null && notes.length() > MAX_NOTES) {
            throw new InvalidOperationException("Uwagi mogą mieć najwyżej " + MAX_NOTES + " znaków");
        }
    }

    private static String lockerCode(String value) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!LOCKER.matcher(code).matches()) {
            throw new InvalidOperationException("Podaj kod paczkomatu, np. WAW01M");
        }
        return code;
    }

    private static String address(String value) {
        String text = trimmed(value);
        if (text == null || text.length() < 10 || text.length() > 200) {
            throw new InvalidOperationException("Podaj pełny adres dostawy: ulica, numer, kod pocztowy i miasto");
        }
        return text;
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
