package pl.warstwa.shop.catalog;

/** Serwer odrzucił zamówienie (np. ktoś właśnie kupił ostatnie sztuki). Komunikat pochodzi z serwera. */
public class OrderRejectedException extends RuntimeException {

    public OrderRejectedException(String detail) {
        super(detail);
    }
}
