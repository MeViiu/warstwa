package pl.warstwa.api.domain.employee;

public enum Role {
    OWNER,
    MANAGER,
    OPERATOR,
    WAREHOUSE,
    SALES;

    /** Ceny zakupu materiałów widzi tylko kierownictwo. */
    public boolean seesPurchasePrices() {
        return this == OWNER || this == MANAGER;
    }
}
