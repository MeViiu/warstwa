package pl.warstwa.shop.catalog;

/** Serwer nie ma takiego zdjęcia albo produkt zniknął ze sprzedaży. */
public class ImageNotFoundException extends RuntimeException {

    public ImageNotFoundException() {
        super("Nie ma takiego zdjęcia");
    }
}
