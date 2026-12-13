package pl.warstwa.api.web.publiccatalog;

public class ShopKeyRejectedException extends RuntimeException {

    public ShopKeyRejectedException() {
        super("Brak lub nieprawidłowy klucz sklepu");
    }
}
