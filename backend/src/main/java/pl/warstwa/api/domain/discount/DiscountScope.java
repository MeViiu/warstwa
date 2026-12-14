package pl.warstwa.api.domain.discount;

/** Gdzie działa kod: w sklepie, przy druku z pliku albo w obu miejscach. */
public enum DiscountScope {
    ALL,
    SHOP,
    PRINT;

    public boolean covers(DiscountScope where) {
        return this == ALL || this == where;
    }
}
