package pl.warstwa.api.domain.common;

import java.util.Locale;

/** Język, w którym klient składał zamówienie; w tym języku dostaje maile. */
public enum CustomerLanguage {

    PL(Locale.forLanguageTag("pl-PL")),
    EN(Locale.ENGLISH);

    private final Locale locale;

    CustomerLanguage(Locale locale) {
        this.locale = locale;
    }

    public Locale locale() {
        return locale;
    }

    /** Fragment adresu sklepu, np. „/en/track”. */
    public String pathSegment() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Zamówienia sprzed dodania języka (i z aplikacji pracowni) są po polsku. */
    public static CustomerLanguage orDefault(CustomerLanguage language) {
        return language == null ? PL : language;
    }
}
