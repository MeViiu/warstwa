package pl.warstwa.desktop.session;

import java.util.EnumSet;
import java.util.Set;

import static pl.warstwa.desktop.session.Role.MANAGER;
import static pl.warstwa.desktop.session.Role.OPERATOR;
import static pl.warstwa.desktop.session.Role.OWNER;
import static pl.warstwa.desktop.session.Role.WAREHOUSE;

/**
 * Działania w obrębie widocznej części, np. edycja magazynu. Ukrywamy przyciski, których rola i tak nie
 * mogłaby użyć; serwer sprawdza te same reguły przy każdym zapytaniu.
 */
public enum Permission {
    SEE_MATERIALS(EnumSet.of(OWNER, MANAGER, OPERATOR, WAREHOUSE)),
    EDIT_INVENTORY(EnumSet.of(OWNER, MANAGER, WAREHOUSE)),
    PRODUCE(EnumSet.of(OWNER, MANAGER, OPERATOR)),
    REFUND(EnumSet.of(OWNER, MANAGER)),
    EDIT_EMPLOYEES(EnumSet.of(OWNER)),
    DELETE_FOREVER(EnumSet.of(OWNER)),
    SEE_PURCHASE_PRICES(EnumSet.of(OWNER, MANAGER));

    private final Set<Role> roles;

    Permission(Set<Role> roles) {
        this.roles = roles;
    }

    public boolean grantedTo(Role role) {
        return role != null && roles.contains(role);
    }
}
