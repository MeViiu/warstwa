package pl.warstwa.app.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Status zamówienia i dozwolone przejścia, tak samo jak na serwerze. Aplikacja pokazuje tylko
 * przejścia, które serwer przyjmie; ostateczną decyzję i tak podejmuje serwer.
 */
public enum OrderStatus {
    NEW("Nowe", true) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Arrays.asList(PAID, CANCELLED);
        }
    },
    PAID("Opłacone", true) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Arrays.asList(IN_PRODUCTION, SHIPPED, CANCELLED);
        }
    },
    IN_PRODUCTION("W produkcji", true) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Arrays.asList(SHIPPED, CANCELLED);
        }
    },
    SHIPPED("Wysłane", false) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    CANCELLED("Anulowane", false) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    UNKNOWN("Nieznany", false) {
        @Override
        public List<OrderStatus> allowedNext() {
            return Collections.emptyList();
        }
    };

    private final String label;
    private final boolean active;

    OrderStatus(String label, boolean active) {
        this.label = label;
        this.active = active;
    }

    public abstract List<OrderStatus> allowedNext();

    public String label() {
        return label;
    }

    /** Zamówienie wymaga jeszcze pracy (nie wysłane i nie anulowane). */
    public boolean isActive() {
        return active;
    }

    /** Status spoza znanej listy (np. z nowszej wersji serwera) nie psuje aplikacji. */
    public static OrderStatus fromName(String name) {
        for (OrderStatus status : values()) {
            if (status.name().equals(name)) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
