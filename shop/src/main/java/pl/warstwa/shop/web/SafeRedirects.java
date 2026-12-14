package pl.warstwa.shop.web;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Powrót na stronę, z której przyszedł klient (np. po „Do koszyka” na liście). Przyjmuje wyłącznie
 * ścieżki tego sklepu, żeby nikt nie mógł użyć formularza do przekierowania na obcą stronę.
 */
final class SafeRedirects {

    private static final Pattern LOCAL_PAGE = Pattern.compile("/(pl|en)(/[A-Za-z0-9._~%\\-/]*)?(\\?[A-Za-z0-9._~%\\-=&+]*)?");
    private static final int MAX_LENGTH = 300;

    private SafeRedirects() {
    }

    static Optional<String> localPath(String candidate) {
        if (candidate == null || candidate.length() > MAX_LENGTH || candidate.contains("//")
                || !LOCAL_PAGE.matcher(candidate).matches()) {
            return Optional.empty();
        }
        return Optional.of(candidate);
    }
}
