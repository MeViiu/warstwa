package pl.warstwa.shop.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

/** Język strony wynika z pierwszego segmentu adresu: /en/... to angielski, wszystko inne polski. */
public class PathLocaleResolver implements LocaleResolver {

    public static final Locale POLISH = Locale.forLanguageTag("pl");

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        return localeForPath(request.getRequestURI());
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        throw new UnsupportedOperationException("Język zmienia się przez adres strony (/pl/ albo /en/)");
    }

    static Locale localeForPath(String path) {
        boolean english = path != null && (path.equals("/en") || path.startsWith("/en/"));
        return english ? Locale.ENGLISH : POLISH;
    }

    /** Ten sam adres w drugim języku, np. /pl/cart → /en/cart. */
    static String withLanguage(String path, String language) {
        String rest = path == null ? "" : path.replaceFirst("^/(pl|en)(?=/|$)", "");
        return "/" + language + (rest.isEmpty() ? "/" : rest);
    }
}
