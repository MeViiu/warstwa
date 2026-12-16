package pl.warstwa.app.data.session;

/** Role pracowników na backendzie i odpowiadające im uprawnienia w aplikacji mobilnej. */
public enum StaffRole {
    OWNER("Właściciel"),
    MANAGER("Kierownik"),
    OPERATOR("Operator"),
    WAREHOUSE("Magazynier"),
    SALES("Sprzedawca");

    private final String displayName;

    StaffRole(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static StaffRole fromName(String name) {
        if (name == null) {
            return SALES;
        }
        for (StaffRole role : values()) {
            if (role.name().equalsIgnoreCase(name)) {
                return role;
            }
        }
        return SALES;
    }

    public boolean isManagerOrOwner() {
        return this == OWNER || this == MANAGER;
    }

    public boolean canSeeProductionWarehouse() {
        return this == OWNER || this == MANAGER || this == OPERATOR || this == WAREHOUSE;
    }

    public boolean canEditInventory() {
        return this == OWNER || this == MANAGER || this == WAREHOUSE;
    }

    public boolean canProduce() {
        return this == OWNER || this == MANAGER || this == OPERATOR;
    }

    public boolean canHandleOrders() {
        return this == OWNER || this == MANAGER || this == WAREHOUSE || this == SALES;
    }

    public boolean canRefund() {
        return isManagerOrOwner();
    }

    public boolean canSeeReports() {
        return isManagerOrOwner();
    }

    public boolean canUseTrash() {
        return isManagerOrOwner();
    }

    public boolean canDeletePermanently() {
        return this == OWNER;
    }

    public boolean canPurchase() {
        return this == OWNER || this == MANAGER || this == WAREHOUSE;
    }

    public boolean canHandlePrintJobs() {
        return this == OWNER || this == MANAGER || this == OPERATOR || this == SALES;
    }

    public boolean canEditPricing() {
        return isManagerOrOwner();
    }

    public boolean canManageDiscounts() {
        return isManagerOrOwner();
    }

    public boolean canSeeEmployees() {
        return isManagerOrOwner();
    }

    public boolean canManageEmployees() {
        return this == OWNER;
    }
}