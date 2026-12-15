package pl.warstwa.app.data.session;

import java.util.Locale;

/** Role pracowników w aplikacji mobilnej odpowiadające uprawnieniom na serwerze. */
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

    public static StaffRole fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return SALES;
        }
        try {
            return StaffRole.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return SALES;
        }
    }

    public boolean canDeletePermanently() {
        return this == OWNER;
    }

    public boolean canUseTrash() {
        return this == OWNER || this == MANAGER;
    }

    public boolean canEditInventory() {
        return this == OWNER || this == MANAGER || this == WAREHOUSE;
    }

    public boolean canProduce() {
        return this == OWNER || this == MANAGER || this == OPERATOR;
    }

    public boolean canSeeProductionWarehouse() {
        return this != SALES;
    }

    public boolean canManagePurchasing() {
        return this == OWNER || this == MANAGER || this == WAREHOUSE;
    }

    public boolean canManagePrintJobs() {
        return this == OWNER || this == MANAGER || this == OPERATOR;
    }

    public boolean canManageAdmin() {
        return this == OWNER || this == MANAGER;
    }
}