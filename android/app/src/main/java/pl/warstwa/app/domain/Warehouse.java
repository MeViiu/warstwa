package pl.warstwa.app.domain;

public enum Warehouse {
    /** Materiały do produkcji, widoczne tylko dla pracowników. */
    PRODUCTION,
    /** Gotowe produkty, których dostępność widzi sklep. */
    SALES
}
