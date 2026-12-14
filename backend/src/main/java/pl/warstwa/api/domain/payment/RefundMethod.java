package pl.warstwa.api.domain.payment;

/** Jak pieniądze wróciły do klienta. */
public enum RefundMethod {
    /** Przez operatora płatności, na to samo konto, z którego klient zapłacił. */
    ONLINE,
    /** Poza systemem (przelew, gotówka), gdy zamówienie opłacono ręcznie. */
    MANUAL
}
