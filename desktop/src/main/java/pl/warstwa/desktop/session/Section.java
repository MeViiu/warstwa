package pl.warstwa.desktop.session;

import java.util.EnumSet;
import java.util.Set;

import static pl.warstwa.desktop.session.Role.MANAGER;
import static pl.warstwa.desktop.session.Role.OPERATOR;
import static pl.warstwa.desktop.session.Role.OWNER;
import static pl.warstwa.desktop.session.Role.SALES;
import static pl.warstwa.desktop.session.Role.WAREHOUSE;

/** Części aplikacji i role, które je widzą (te same zasady co {@code Roles} na serwerze). */
public enum Section {
    DASHBOARD(EnumSet.allOf(Role.class)),
    PRINT_REQUESTS(EnumSet.of(OWNER, MANAGER, OPERATOR, SALES)),
    ORDERS(EnumSet.of(OWNER, MANAGER, WAREHOUSE, SALES)),
    /** Produkty widzą wszyscy; materiały produkcyjne tylko {@link Permission#SEE_MATERIALS}. */
    INVENTORY(EnumSet.allOf(Role.class)),
    PRODUCTION(EnumSet.of(OWNER, MANAGER, OPERATOR, WAREHOUSE)),
    PRINTERS(EnumSet.of(OWNER, MANAGER, OPERATOR, WAREHOUSE)),
    PURCHASING(EnumSet.of(OWNER, MANAGER, WAREHOUSE)),
    REPORTS(EnumSet.of(OWNER, MANAGER)),
    DISCOUNTS(EnumSet.of(OWNER, MANAGER)),
    PRICING(EnumSet.of(OWNER, MANAGER)),
    EMAILS(EnumSet.of(OWNER, MANAGER)),
    EMPLOYEES(EnumSet.of(OWNER, MANAGER)),
    TRASH(EnumSet.of(OWNER, MANAGER));

    private final Set<Role> roles;

    Section(Set<Role> roles) {
        this.roles = roles;
    }

    boolean allows(Role role) {
        return role != null && roles.contains(role);
    }
}
