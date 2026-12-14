package pl.warstwa.api.infrastructure.payment;

import pl.warstwa.api.application.payment.PaymentGateway;
import pl.warstwa.api.domain.payment.Payment;

import java.math.BigDecimal;

/**
 * Płatności testowe na własnym komputerze: klient trafia na stronę sklepu z przyciskami „Zapłać” i „Odrzuć”
 * zamiast do operatora. Nie ma tam żadnych pól na dane karty. Włączane tylko w profilu „local”.
 */
public class SandboxPaymentGateway implements PaymentGateway {

    public static final String NAME = "SANDBOX";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Checkout start(Payment payment, String description, String returnUrl) {
        return new Checkout(returnUrl + "/sandbox", payment.getPublicId());
    }

    /** Zwrot testowy niczego nie przelewa; dostaje identyfikator jak u operatora. */
    @Override
    public String refund(Payment payment, BigDecimal amount, String idempotencyKey) {
        return "sandbox_re_" + idempotencyKey;
    }
}
