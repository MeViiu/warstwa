package pl.warstwa.desktop.ui.format;

import java.util.Arrays;
import java.util.List;

/** Zamówienie u dostawcy: szkic, wysłane do dostawcy, przyjęte (towar wchodzi na stan) albo anulowane. */
public enum PurchaseStatus {
    DRAFT("Szkic", "", "contrast"),
    ORDERED("Zamówione u dostawcy", "Wyślij do dostawcy", ""),
    RECEIVED("Dostawa przyjęta", "Przyjmij dostawę", "success"),
    CANCELLED("Anulowane", "Anuluj zamówienie", "error");

    private final String label;
    private final String action;
    private final String badge;

    PurchaseStatus(String label, String action, String badge) {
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

    public List<PurchaseStatus> next() {
        return switch (this) {
            case DRAFT -> List.of(ORDERED, CANCELLED);
            case ORDERED -> List.of(RECEIVED, CANCELLED);
            case RECEIVED, CANCELLED -> List.of();
        };
    }

    public static PurchaseStatus of(String name) {
        return Arrays.stream(values()).filter(status -> status.name().equals(name)).findFirst().orElse(DRAFT);
    }
}
