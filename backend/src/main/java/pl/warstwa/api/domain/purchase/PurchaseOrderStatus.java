package pl.warstwa.api.domain.purchase;

import java.util.EnumSet;
import java.util.Set;

/** Etapy zamówienia u dostawcy. Każdy status sam wie, dokąd wolno z niego przejść. */
public enum PurchaseOrderStatus {
    /** Szkic: można jeszcze zmieniać pozycje. */
    DRAFT {
        @Override
        Set<PurchaseOrderStatus> allowedNext() {
            return EnumSet.of(ORDERED, CANCELLED);
        }
    },
    /** Wysłane do dostawcy, czekamy na dostawę. */
    ORDERED {
        @Override
        Set<PurchaseOrderStatus> allowedNext() {
            return EnumSet.of(RECEIVED, CANCELLED);
        }
    },
    /** Dostawa przyjęta, materiały są na stanie. */
    RECEIVED {
        @Override
        Set<PurchaseOrderStatus> allowedNext() {
            return EnumSet.noneOf(PurchaseOrderStatus.class);
        }
    },
    CANCELLED {
        @Override
        Set<PurchaseOrderStatus> allowedNext() {
            return EnumSet.noneOf(PurchaseOrderStatus.class);
        }
    };

    abstract Set<PurchaseOrderStatus> allowedNext();

    public boolean canTransitionTo(PurchaseOrderStatus next) {
        return allowedNext().contains(next);
    }
}
