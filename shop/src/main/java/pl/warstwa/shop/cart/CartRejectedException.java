package pl.warstwa.shop.cart;

/** Koszyk nie przyjął zmiany. Zawiera klucz komunikatu, żeby pokazać go w języku strony. */
public class CartRejectedException extends RuntimeException {

    private final String messageKey;
    private final transient Object[] messageArgs;

    public CartRejectedException(String messageKey, Object... messageArgs) {
        super(messageKey);
        this.messageKey = messageKey;
        this.messageArgs = messageArgs;
    }

    public String messageKey() {
        return messageKey;
    }

    public Object[] messageArgs() {
        return messageArgs.clone();
    }
}
