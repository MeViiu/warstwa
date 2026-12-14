package pl.warstwa.shop.print;

/** Serwer odrzucił plik albo dane (np. model za duży na stół). Komunikat pochodzi z serwera. */
public class QuoteRejectedException extends RuntimeException {

    public QuoteRejectedException(String detail) {
        super(detail);
    }
}
