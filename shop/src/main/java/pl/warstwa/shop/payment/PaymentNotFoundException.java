package pl.warstwa.shop.payment;

/** Nie ma takiej płatności (albo zlecenia o tym numerze i kodzie). */
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException() {
        super("Nie ma takiej płatności");
    }
}
