package pl.warstwa.api.domain.quote;

import java.util.EnumSet;
import java.util.Set;

/** Etapy zlecenia druku z pliku klienta. Każdy status sam wie, dokąd wolno z niego przejść. */
public enum PrintRequestStatus {
    /** Sama wycena: klient jeszcze nie zamówił. Szkice są po dobie usuwane. */
    DRAFT {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.of(NEW);
        }
    },
    NEW {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.of(ACCEPTED, REJECTED, CANCELLED);
        }
    },
    ACCEPTED {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.of(PRINTING, CANCELLED);
        }
    },
    PRINTING {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.of(SHIPPED, CANCELLED);
        }
    },
    SHIPPED {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.noneOf(PrintRequestStatus.class);
        }
    },
    REJECTED {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.noneOf(PrintRequestStatus.class);
        }
    },
    CANCELLED {
        @Override
        Set<PrintRequestStatus> allowedNext() {
            return EnumSet.noneOf(PrintRequestStatus.class);
        }
    };

    abstract Set<PrintRequestStatus> allowedNext();

    public boolean canTransitionTo(PrintRequestStatus next) {
        return allowedNext().contains(next);
    }
}
