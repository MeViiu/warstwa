package pl.warstwa.api.application.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param sandbox             testowe płatności bez operatora (tylko praca na własnym komputerze)
 * @param stripeSecretKey     klucz tajny Stripe (sk_test_... albo sk_live_...), tylko ze zmiennej środowiskowej
 * @param stripeWebhookSecret sekret podpisu powiadomień Stripe (whsec_...)
 */
@ConfigurationProperties(prefix = "warstwa.payments")
public record PaymentProperties(boolean sandbox, String stripeSecretKey, String stripeWebhookSecret) {

    public boolean stripeEnabled() {
        return stripeSecretKey != null && !stripeSecretKey.isBlank();
    }
}
