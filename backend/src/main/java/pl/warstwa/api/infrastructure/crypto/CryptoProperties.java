package pl.warstwa.api.infrastructure.crypto;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "warstwa.crypto")
public record CryptoProperties(@NotBlank String key) {
}
