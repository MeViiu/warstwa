package pl.warstwa.shop.print;

/** Wycena wygasła (po dobie), została już zamówiona albo nie należy do tej sesji. */
public class QuoteNotFoundException extends RuntimeException {

    public QuoteNotFoundException() {
        super("Nie ma takiej wyceny");
    }
}
