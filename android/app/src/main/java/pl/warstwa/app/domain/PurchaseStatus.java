package pl.warstwa.app.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Status zamówienia u dostawcy, jak na serwerze. Każdy status ma też nazwę akcji,
 * która do niego prowadzi (np. przycisk „Przyjmij dostawę” ustawia „Przyjęte”).
 */
public enum PurchaseStatus {
    DRAFT("Szkic", "") {
        @Override
        public List<PurchaseStatus> allowedNext() {
            return Arrays.asList(ORDERED, CANCELLED);
        }
    },
    ORDERED("Zamówione u dostawcy", "Wyślij do dostawcy") {
        @Override
        public List<PurchaseStatus> allowedNext() {
            return Arrays.asList(RECEIVED, CANCELLED);
        }
    },
    RECEIVED("Dostawa przyjęta", "Przyjmij dostawę") {
        @Override
        public List<PurchaseStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    CANCELLED("Anulowane", "Anuluj zamówienie") {
        @Override
        public List<PurchaseStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    UNKNOWN("Nieznany", "") {
        @Override
        public List<PurchaseStatus> allowedNext() {
            return Collections.emptyList();
        }
    };

    private final String label;
    private final String actionLabel;

    PurchaseStatus(String label, String actionLabel) {
        this.label = label;
        this.actionLabel = actionLabel;
    }

    public abstract List<PurchaseStatus> allowedNext();

    public String label() {
        return label;
    }

    /** Tekst przycisku, który przestawia zamówienie na ten status. */
    public String actionLabel() {
        return actionLabel;
    }

    public static PurchaseStatus fromName(String name) {
        for (PurchaseStatus status : values()) {
            if (status.name().equals(name)) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
