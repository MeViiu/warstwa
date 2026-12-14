package pl.warstwa.api.infrastructure.payment;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import pl.warstwa.api.application.payment.PaymentGateway;
import pl.warstwa.api.application.payment.PaymentProperties;

/** Stripe, gdy podano klucz; inaczej płatności testowe, jeśli je włączono; inaczej brak płatności online. */
@Configuration
public class PaymentConfig {

    @Bean
    public PaymentGateway paymentGateway(PaymentProperties properties, RestClient.Builder builder) {
        if (properties.stripeEnabled()) {
            return new StripePaymentGateway(builder, properties.stripeSecretKey());
        }
        return properties.sandbox() ? new SandboxPaymentGateway() : new DisabledPaymentGateway();
    }
}
