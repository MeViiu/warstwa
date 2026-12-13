package pl.warstwa.api.infrastructure.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Sprawdza klucz sklepu w czasie niezależnym od treści, żeby nie dało się go zgadywać po czasie odpowiedzi. */
@Component
public class ShopKeyVerifier {

    private final byte[] expected;

    public ShopKeyVerifier(ShopProperties properties) {
        String key = properties.apiKey();
        this.expected = key == null || key.isBlank() ? null : key.getBytes(StandardCharsets.UTF_8);
    }

    public boolean isValid(String provided) {
        return expected != null && provided != null
                && MessageDigest.isEqual(expected, provided.getBytes(StandardCharsets.UTF_8));
    }
}
