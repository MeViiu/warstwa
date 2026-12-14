package pl.warstwa.shop.cart;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String sku) {
        super("Nie ma produktu " + sku);
    }
}
