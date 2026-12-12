package pl.warstwa.api.infrastructure.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param jwtSecret       klucz HMAC w Base64, co najmniej 32 bajty
 * @param tokenTtl        ważność tokenu dostępu
 * @param maxFailedLogins po ilu nieudanych logowaniach konto jest czasowo blokowane
 * @param lockout         na jak długo
 */
@Validated
@ConfigurationProperties(prefix = "warstwa.security")
public record SecurityProperties(
        @NotBlank String jwtSecret,
        @NotNull Duration tokenTtl,
        @Min(1) int maxFailedLogins,
        @NotNull Duration lockout) {
}
