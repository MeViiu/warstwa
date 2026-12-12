package pl.warstwa.api.infrastructure.security;

/** Reguły dostępu w jednym miejscu, używane w adnotacjach {@code @PreAuthorize}. */
public final class Roles {

    public static final String STAFF = "isAuthenticated()";
    public static final String INVENTORY_READ = "hasAnyRole('OWNER','MANAGER','OPERATOR','WAREHOUSE')";
    public static final String INVENTORY_WRITE = "hasAnyRole('OWNER','MANAGER','WAREHOUSE')";
    public static final String RECIPES_WRITE = "hasAnyRole('OWNER','MANAGER')";
    public static final String PRODUCTION_RUN = "hasAnyRole('OWNER','MANAGER','OPERATOR')";
    public static final String ORDERS = "hasAnyRole('OWNER','MANAGER','WAREHOUSE','SALES')";
    public static final String PURCHASING = "hasAnyRole('OWNER','MANAGER','WAREHOUSE')";
    public static final String EMPLOYEES_READ = "hasAnyRole('OWNER','MANAGER')";
    public static final String PRINT_REQUESTS = "hasAnyRole('OWNER','MANAGER','OPERATOR','SALES')";
    public static final String PRICING = "hasAnyRole('OWNER','MANAGER')";
    public static final String REFUNDS = "hasAnyRole('OWNER','MANAGER')";
    public static final String REPORTS = "hasAnyRole('OWNER','MANAGER')";
    public static final String OWNER = "hasRole('OWNER')";
    public static final String TRASH = "hasAnyRole('OWNER','MANAGER')";

    private Roles() {
    }
}
