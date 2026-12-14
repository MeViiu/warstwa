package pl.warstwa.shop.catalog;

/** Serwer nie przyjął kodu rabatowego. Komunikat (np. „Ten kod wygasł”) pochodzi z serwera. */
public class DiscountRejectedException extends RuntimeException {

    public DiscountRejectedException(String detail) {
        super(detail);
    }
}
