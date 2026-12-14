package pl.warstwa.api.domain.payment;

/** Stan płatności online. */
public enum PaymentStatus {
    /** Klient został skierowany do operatora i jeszcze nie zapłacił. */
    PENDING,
    /** Opłacona; mogła zostać zwrócona w części (zobacz kwotę zwrotów). */
    PAID,
    /** Operator odrzucił płatność albo klient z niej zrezygnował; można zacząć nową. */
    FAILED,
    /** Cała kwota wróciła do klienta. */
    REFUNDED
}
