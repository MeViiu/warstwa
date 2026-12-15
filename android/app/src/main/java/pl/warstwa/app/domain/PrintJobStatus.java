package pl.warstwa.app.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Etap zlecenia druku z pliku klienta (jak na serwerze) z nazwą przycisku, który do niego prowadzi. */
public enum PrintJobStatus {
    NEW("Do sprawdzenia", "") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Arrays.asList(ACCEPTED, REJECTED, CANCELLED);
        }
    },
    ACCEPTED("Potwierdzone", "Potwierdź zlecenie") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Arrays.asList(PRINTING, CANCELLED);
        }
    },
    PRINTING("W druku", "Rozpocznij druk") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Arrays.asList(SHIPPED, CANCELLED);
        }
    },
    SHIPPED("Wysłane", "Oznacz jako wysłane") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    REJECTED("Odrzucone", "Odrzuć") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Collections.emptyList();
        }

        @Override
        public boolean needsNote() {
            return true;
        }
    },
    CANCELLED("Anulowane", "Anuluj") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Collections.emptyList();
        }
    },
    UNKNOWN("Nieznany", "") {
        @Override
        public List<PrintJobStatus> allowedNext() {
            return Collections.emptyList();
        }
    };

    private final String label;
    private final String actionLabel;

    PrintJobStatus(String label, String actionLabel) {
        this.label = label;
        this.actionLabel = actionLabel;
    }

    public abstract List<PrintJobStatus> allowedNext();

    /** Odrzucenie trzeba klientowi wyjaśnić, więc wymaga notatki. */
    public boolean needsNote() {
        return false;
    }

    public String label() {
        return label;
    }

    public String actionLabel() {
        return actionLabel;
    }

    public static PrintJobStatus fromName(String name) {
        for (PrintJobStatus status : values()) {
            if (status.name().equals(name)) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
