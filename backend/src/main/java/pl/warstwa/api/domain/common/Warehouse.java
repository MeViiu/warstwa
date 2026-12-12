package pl.warstwa.api.domain.common;

public enum Warehouse {
    /** Materiały do produkcji. Widoczne wyłącznie dla pracowników. */
    PRODUCTION,
    /** Gotowe produkty. Dostępność jest widoczna w sklepie. */
    SALES
}
