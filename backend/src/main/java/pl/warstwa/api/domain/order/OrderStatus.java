package pl.warstwa.api.domain.order;

import java.util.EnumSet;
import java.util.Set;

/** Każdy status sam wie, do jakich statusów wolno z niego przejść. */
public enum OrderStatus {
    NEW {
        @Override
        Set<OrderStatus> allowedNext() {
            return EnumSet.of(PAID, CANCELLED);
        }
    },
    PAID {
        @Override
        Set<OrderStatus> allowedNext() {
            return EnumSet.of(IN_PRODUCTION, SHIPPED, CANCELLED);
        }
    },
    IN_PRODUCTION {
        @Override
        Set<OrderStatus> allowedNext() {
            return EnumSet.of(SHIPPED, CANCELLED);
        }
    },
    SHIPPED {
        @Override
        Set<OrderStatus> allowedNext() {
            return EnumSet.noneOf(OrderStatus.class);
        }
    },
    CANCELLED {
        @Override
        Set<OrderStatus> allowedNext() {
            return EnumSet.noneOf(OrderStatus.class);
        }

        @Override
        public boolean releasesStock() {
            return true;
        }
    };

    abstract Set<OrderStatus> allowedNext();

    public boolean canTransitionTo(OrderStatus next) {
        return allowedNext().contains(next);
    }

    public boolean releasesStock() {
        return false;
    }
}
