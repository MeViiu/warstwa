package pl.warstwa.api.domain.common;

public enum StockUnit {
    GRAM("g", true),
    PIECE("szt.", false),
    MILLILITER("ml", true);

    private final String symbol;
    private final boolean fractionsAllowed;

    StockUnit(String symbol, boolean fractionsAllowed) {
        this.symbol = symbol;
        this.fractionsAllowed = fractionsAllowed;
    }

    public String symbol() {
        return symbol;
    }

    public boolean allowsFractions() {
        return fractionsAllowed;
    }
}
