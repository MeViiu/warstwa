package pl.warstwa.api.infrastructure.printer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param allowedSubnet sieć drukarek (VLAN); z adresami spoza niej serwer się nie połączy
 * @param mqttTimeout   ile czekać na raport z drukarki
 */
@Validated
@ConfigurationProperties(prefix = "warstwa.printers")
public record PrinterProperties(@NotBlank String allowedSubnet, @NotNull Duration mqttTimeout) {
}
