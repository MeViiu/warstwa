package pl.warstwa.api.infrastructure.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Przykładowe dane do pracy lokalnej. Włączone tylko w profilu "local".
 *
 * @param defaultPassword wspólne hasło kont testowych (patrz README)
 */
@ConfigurationProperties(prefix = "warstwa.seed")
public record SeedProperties(boolean enabled, String defaultPassword) {
}
