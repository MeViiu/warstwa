package pl.warstwa.api.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param apiKey    klucz, którym serwer sklepu WWW podpisuje zamówienia; pusty wyłącza przyjmowanie zamówień
 * @param publicUrl adres sklepu widziany przez klientów, używany w linkach w mailach
 */
@ConfigurationProperties(prefix = "warstwa.shop")
public record ShopProperties(String apiKey, String publicUrl) {
}
