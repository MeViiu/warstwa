package pl.warstwa.shop.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param apiUrl adres serwera Warstwa (mikroserwis REST)
 * @param apiKey klucz, którym sklep podpisuje zamówienia; zna go tylko serwer sklepu, nigdy przeglądarka
 */
@Validated
@ConfigurationProperties(prefix = "warstwa.shop")
public record ShopProperties(@NotBlank String apiUrl, String apiKey) {
}
