package pl.warstwa.api.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import pl.warstwa.api.domain.printer.FilamentMatcher;
import pl.warstwa.api.domain.production.ProductionPlanner;
import pl.warstwa.api.domain.purchase.ReorderPlanner;
import pl.warstwa.api.domain.quote.QuoteCalculator;

import java.time.Clock;

/** Obiekty domeny nie znają Springa, więc rejestrujemy je tutaj. Beany Springa są singletonami. */
@Configuration
@EnableScheduling
public class CoreConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ProductionPlanner productionPlanner() {
        return new ProductionPlanner();
    }

    @Bean
    public FilamentMatcher filamentMatcher() {
        return new FilamentMatcher();
    }

    @Bean
    public ReorderPlanner reorderPlanner() {
        return new ReorderPlanner();
    }

    @Bean
    QuoteCalculator quoteCalculator() {
        return new QuoteCalculator();
    }
}
