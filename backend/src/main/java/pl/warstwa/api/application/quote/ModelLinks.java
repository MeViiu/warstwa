package pl.warstwa.api.application.quote;

import org.springframework.stereotype.Component;
import pl.warstwa.api.domain.common.NotFoundException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Krótkotrwałe linki do pliku modelu, np. dla Bambu Studio, które pobiera plik samo i nie zna tokenu
 * logowania pracownika. Link zawiera numer zlecenia i czas ważności podpisane HMAC-SHA256 kluczem,
 * który istnieje tylko w pamięci serwera: po restarcie stare linki przestają działać.
 */
@Component
public class ModelLinks {

    static final Duration LIFETIME = Duration.ofMinutes(15);
    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] key = new byte[32];
    private final Clock clock;

    public ModelLinks(Clock clock) {
        this.clock = clock;
        new SecureRandom().nextBytes(key);
    }

    public record Link(String token, Instant expiresAt) {
    }

    public Link create(long requestId) {
        Instant expiresAt = clock.instant().plus(LIFETIME);
        byte[] payload = ByteBuffer.allocate(16).putLong(requestId).putLong(expiresAt.getEpochSecond()).array();
        return new Link(ENCODER.encodeToString(payload) + "." + ENCODER.encodeToString(sign(payload)), expiresAt);
    }

    /**
     * Numer zlecenia z ważnego linku. Zły podpis, zmieniona treść i przeterminowany link dają tę samą
     * odpowiedź „nie znaleziono”, żeby nie podpowiadać, co jest nie tak.
     */
    public long verify(String token) {
        try {
            int dot = token == null ? -1 : token.indexOf('.');
            if (dot <= 0 || token.length() > 200) {
                throw notFound();
            }
            byte[] payload = DECODER.decode(token.substring(0, dot));
            byte[] signature = DECODER.decode(token.substring(dot + 1));
            if (payload.length != 16 || !MessageDigest.isEqual(sign(payload), signature)) {
                throw notFound();
            }
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            long requestId = buffer.getLong();
            if (clock.instant().isAfter(Instant.ofEpochSecond(buffer.getLong()))) {
                throw notFound();
            }
            return requestId;
        } catch (IllegalArgumentException e) {
            throw notFound();
        }
    }

    private byte[] sign(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return mac.doFinal(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Brak HMAC-SHA256 w Javie", e);
        }
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Link do modelu", "nieważny");
    }
}
