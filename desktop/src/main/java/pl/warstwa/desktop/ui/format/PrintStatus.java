package pl.warstwa.desktop.ui.format;

import java.util.Arrays;
import java.util.List;

/**
 * Etapy zlecenia druku z nazwami dla pracowni i przyciskami przejść (te same reguły co na serwerze;
 * serwer i tak odrzuci niedozwoloną zmianę).
 */
public enum PrintStatus {
    NEW("Nowe", "", "contrast"),
    ACCEPTED("Przyjęte", "Przyjmij", ""),
    PRINTING("W druku", "Rozpocznij druk", ""),
    SHIPPED("Wysłane", "Oznacz jako wysłane", "success"),
    REJECTED("Odrzucone", "Odrzuć", "error"),
    CANCELLED("Anulowane", "Anuluj", "error");

    private final String label;
    private final String action;
    private final String badge;

    PrintStatus(String label, String action, String badge) {
        this.label = label;
        this.action = action;
        this.badge = badge;
    }

    public String label() {
        return label;
    }

    /** Tekst przycisku, który przestawia zlecenie na ten status. */
    public String action() {
        return action;
    }

    /** Wariant plakietki Lumo (np. „success”), pusty dla zwykłej. */
    public String badge() {
        return badge;
    }

    public List<PrintStatus> next() {
        return switch (this) {
            case NEW -> List.of(ACCEPTED, REJECTED, CANCELLED);
            case ACCEPTED -> List.of(PRINTING, CANCELLED);
            case PRINTING -> List.of(SHIPPED, CANCELLED);
            case SHIPPED, REJECTED, CANCELLED -> List.of();
        };
    }

    /** Zlecenie czeka na pracownię (jeszcze nie wysłane ani zamknięte). */
    public boolean open() {
        return !next().isEmpty();
    }

    /** Klient musi dostać powód odrzucenia. */
    public boolean needsNote() {
        return this == REJECTED;
    }

    public static PrintStatus of(String name) {
        return Arrays.stream(values()).filter(status -> status.name().equals(name)).findFirst().orElse(NEW);
    }
}
