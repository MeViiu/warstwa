package pl.warstwa.api.domain.quote;

/** Sposób dostawy. Ceny są w cenniku ({@link PricingSettings}), żeby właściciel mógł je zmieniać. */
public enum ShippingMethod {
    PARCEL_LOCKER {
        @Override
        public boolean needsAddress() {
            return false;
        }

        @Override
        public boolean needsLocker() {
            return true;
        }
    },
    COURIER {
        @Override
        public boolean needsAddress() {
            return true;
        }

        @Override
        public boolean needsLocker() {
            return false;
        }
    },
    PICKUP {
        @Override
        public boolean needsAddress() {
            return false;
        }

        @Override
        public boolean needsLocker() {
            return false;
        }
    };

    public abstract boolean needsAddress();

    public abstract boolean needsLocker();
}
