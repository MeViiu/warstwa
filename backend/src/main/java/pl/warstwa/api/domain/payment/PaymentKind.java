package pl.warstwa.api.domain.payment;

/** Za co jest płatność: zamówienie ze sklepu albo zlecenie druku z pliku klienta. */
public enum PaymentKind {
    ORDER,
    PRINT_REQUEST
}
