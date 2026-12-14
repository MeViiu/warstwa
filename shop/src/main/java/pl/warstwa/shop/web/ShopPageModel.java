package pl.warstwa.shop.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.ModelMap;
import org.springframework.web.util.WebUtils;
import pl.warstwa.shop.cart.Cart;

import java.util.Locale;

/** Dane wspólne dla każdej strony: język, adres w drugim języku, motyw i liczba sztuk w koszyku. */
final class ShopPageModel {

    static final String THEME_COOKIE = "theme";

    private ShopPageModel() {
    }

    static void fill(ModelMap model, HttpServletRequest request, Locale locale, Cart cart) {
        String language = "en".equals(locale.getLanguage()) ? "en" : "pl";
        String otherLanguage = "en".equals(language) ? "pl" : "en";
        String path = request.getRequestURI();
        model.addAttribute("lang", language);
        model.addAttribute("otherLang", otherLanguage);
        model.addAttribute("alternatePath", PathLocaleResolver.withLanguage(path, otherLanguage));
        model.addAttribute("plPath", PathLocaleResolver.withLanguage(path, "pl"));
        model.addAttribute("enPath", PathLocaleResolver.withLanguage(path, "en"));
        model.addAttribute("theme", theme(request));
        model.addAttribute("cartCount", cart.itemCount());
        String query = request.getQueryString();
        model.addAttribute("currentPath", query == null ? path : path + "?" + query);
    }

    /** Wybrany motyw albo null, gdy strona ma iść za ustawieniem urządzenia. */
    private static String theme(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, THEME_COOKIE);
        if (cookie == null) {
            return null;
        }
        return "dark".equals(cookie.getValue()) || "light".equals(cookie.getValue()) ? cookie.getValue() : null;
    }
}
