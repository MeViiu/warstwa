package pl.warstwa.desktop.ui.format;

import java.util.Arrays;
import java.util.List;

/** Statusy zamówień ze sklepu z nazwami i przyciskami przejść, jak na serwerze. */
public enum OrderStatus {
    NEW("Nowe", "", "contrast"),
    PAID("Opłacone", "Oznacz jako opłacone", ""),
    IN_PRODUCTION("W produkcji", "Do produkcji", ""),
    SHIPPED("Wysłane", "Oznacz jako wysłane", "success"),
    CANCELLED("Anulowane", "Anuluj", "error");

    private final String label;
    private final String action;
    private final String badge;

    OrderStatus(String label, String action, String badge) {
        this.label = label;
        this.action = action;
        this.badge = badge;
    }

    public String label() {
        return label;
    }

    public String action() {
        return action;
    }

    public String badge() {
        return badge;
    }

    public List<OrderStatus> next() {
        return switch (this) {
            case NEW -> List.of(PAID, CANCELLED);
            case PAID -> List.of(IN_PRODUCTION, SHIPPED, CANCELLED);
            case IN_PRODUCTION -> List.of(SHIPPED, CANCELLED);
            case SHIPPED, CANCELLED -> List.of();
        };
    }

    public boolean open() {
        return !next().isEmpty();
    }

    public static OrderStatus of(String name) {
        return Arrays.stream(values()).filter(status -> status.name().equals(name)).findFirst().orElse(NEW);
    }
}
