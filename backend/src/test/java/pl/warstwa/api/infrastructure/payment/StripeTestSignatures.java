package pl.warstwa.api.infrastructure.payment;

import java.time.Instant;
import java.util.HexFormat;

/** Podpisuje treść tak jak Stripe, żeby testy mogły wysłać prawdziwe (i podrobione) powiadomienia. */
public final class StripeTestSignatures {

    private StripeTestSignatures() {
    }

    public static String sign(String payload, String secret, Instant signedAt) {
        String timestamp = String.valueOf(signedAt.getEpochSecond());
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(StripeSignature.hmac(secret, timestamp + "." + payload));
    }
}
