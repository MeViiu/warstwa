package pl.warstwa.api.application.payment;

import pl.warstwa.api.domain.payment.Payment;

import java.math.BigDecimal;

/** Operator płatności. Zaczyna płatność i mówi, dokąd skierować klienta. */
public interface PaymentGateway {

    /** Nazwa zapisywana przy płatności, np. STRIPE. */
    String name();

    /**
     * @param returnUrl adres sklepu, na który klient wraca po płatności (udanej lub nie)
     */
    Checkout start(Payment payment, String description, String returnUrl);

    /**
     * Oddaje klientowi {@code amount} z opłaconej płatności, tą samą metodą, którą zapłacił.
     *
     * @param idempotencyKey ten sam klucz przy ponowieniu nie wykona drugiego zwrotu
     * @return identyfikator zwrotu u operatora
     */
    String refund(Payment payment, BigDecimal amount, String idempotencyKey);

    /** Gdzie skierować klienta i jak operator nazywa tę płatność u siebie. */
    record Checkout(String redirectUrl, String providerReference) {
    }
}
