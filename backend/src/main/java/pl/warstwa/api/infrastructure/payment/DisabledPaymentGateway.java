package pl.warstwa.api.infrastructure.payment;

import pl.warstwa.api.application.payment.PaymentGateway;
import pl.warstwa.api.application.payment.PaymentsDisabledException;
import pl.warstwa.api.domain.payment.Payment;

import java.math.BigDecimal;

/** Brak skonfigurowanego operatora: sklep pokazuje zamówienie bez płatności online. */
public class DisabledPaymentGateway implements PaymentGateway {

    @Override
    public String name() {
        return "NONE";
    }

    @Override
    public Checkout start(Payment payment, String description, String returnUrl) {
        throw new PaymentsDisabledException();
    }

    @Override
    public String refund(Payment payment, BigDecimal amount, String idempotencyKey) {
        throw new PaymentsDisabledException();
    }
}
