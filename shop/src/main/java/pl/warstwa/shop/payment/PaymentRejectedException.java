package pl.warstwa.shop.payment;

/** Serwer nie rozpoczął płatności (np. płatności są wyłączone albo zamówienie jest już opłacone). */
public class PaymentRejectedException extends RuntimeException {

    public PaymentRejectedException(String detail) {
        super(detail);
    }
}
