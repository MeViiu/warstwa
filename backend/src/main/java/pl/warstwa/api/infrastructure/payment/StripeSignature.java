package pl.warstwa.api.infrastructure.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Sprawdza nagłówek {@code Stripe-Signature} (t=czas,v1=HMAC-SHA256 z „czas.treść”). Bez poprawnego podpisu
 * nikt nie może udawać Stripe i oznaczyć zamówienia jako opłaconego. Stary podpis jest odrzucany (powtórka ataku).
 */
public final class StripeSignature {

    static final Duration TOLERANCE = Duration.ofMinutes(5);

    private StripeSignature() {
    }

    public static boolean isValid(String payload, String header, String secret, Instant now) {
        if (payload == null || header == null || secret == null || secret.isBlank()) {
            return false;
        }
        String timestamp = null;
        String[] parts = header.split(",");
        for (String part : parts) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && "t".equals(pair[0])) {
                timestamp = pair[1];
            }
        }
        if (timestamp == null) {
            return false;
        }
        try {
            Instant signedAt = Instant.ofEpochSecond(Long.parseLong(timestamp));
            if (Duration.between(signedAt, now).abs().compareTo(TOLERANCE) > 0) {
                return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
        byte[] expected = hmac(secret, timestamp + "." + payload);
        for (String part : parts) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && "v1".equals(pair[0]) && pair[1].matches("[0-9a-f]{64}")
                    && MessageDigest.isEqual(expected, HexFormat.of().parseHex(pair[1]))) {
                return true;
            }
        }
        return false;
    }

    static byte[] hmac(String secret, String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Brak algorytmu HmacSHA256", e);
        }
    }
}
