package pl.warstwa.desktop.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.core.Ordered;
import pl.warstwa.desktop.api.ApiJson;
import pl.warstwa.desktop.platform.BrowserShell;
import pl.warstwa.desktop.platform.DesktopShell;

import java.time.Clock;

@Configuration
public class DesktopConfig {

    /** Ten sam tolerancyjny odczyt JSON w aplikacji co w testach (patrz {@link ApiJson}). */
    @Bean
    public JsonMapperBuilderCustomizer tolerantJson() {
        return ApiJson::tolerant;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Nagłówki bezpieczeństwa dla każdej odpowiedzi: bez osadzania w ramkach innych stron,
     * bez zgadywania typu plików i bez wysyłania adresu strony dalej.
     */
    @Bean
    public FilterRegistrationBean<Filter> securityHeaders() {
        Filter filter = (request, response, chain) -> {
            HttpServletResponse http = (HttpServletResponse) response;
            http.setHeader("X-Frame-Options", "DENY");
            http.setHeader("X-Content-Type-Options", "nosniff");
            http.setHeader("Referrer-Policy", "no-referrer");
            http.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
            http.setHeader("Content-Security-Policy", "frame-ancestors 'none'");
            chain.doFilter(request, response);
        };
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/*");
        return registration;
    }

    /** Tryb przeglądarki; program na komputer rejestruje przy starcie własną powłokę okna. */
    @Bean
    @ConditionalOnMissingBean(DesktopShell.class)
    public DesktopShell browserShell() {
        return new BrowserShell();
    }

    /** Tylko w programie na komputer: interfejs przyjmuje zapytania wyłącznie z okna programu. */
    @Bean
    @ConditionalOnProperty(name = "warstwa.desktop.launch-token")
    public FilterRegistrationBean<LaunchTokenFilter> launchToken(
            @Value("${warstwa.desktop.launch-token}") String token) {
        FilterRegistrationBean<LaunchTokenFilter> registration = new FilterRegistrationBean<>(new LaunchTokenFilter(token));
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
