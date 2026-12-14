package pl.warstwa.shop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.annotation.SessionScope;
import org.springframework.web.servlet.LocaleResolver;
import pl.warstwa.shop.cart.Cart;
import pl.warstwa.shop.print.PrintQuotes;
import pl.warstwa.shop.web.PathLocaleResolver;

import java.time.Clock;

@Configuration
public class WebConfig {

    /** Język wynika z adresu strony: /pl/... albo /en/..., więc każda wersja ma własny adres dla Google. */
    @Bean
    public LocaleResolver localeResolver() {
        return new PathLocaleResolver();
    }

    /** Czas sklepu (np. do oznaczenia „Nowość”); w testach można podstawić stały zegar. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }


    /** Każdy odwiedzający ma własny koszyk w sesji na serwerze; przeglądarka trzyma tylko identyfikator sesji. */
    @Bean
    @SessionScope
    public Cart cart() {
        return new Cart();
    }

    /** Klucze wycen druku tego odwiedzającego; tak jak koszyk zostają na serwerze. */
    @Bean
    @SessionScope
    public PrintQuotes printQuotes() {
        return new PrintQuotes();
    }
}
