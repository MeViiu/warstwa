package pl.warstwa.desktop.session;

import java.util.Arrays;
import java.util.Optional;

/** Role pracowników, takie same jak na serwerze. O dostępie i tak decyduje serwer; tu tylko ukrywamy menu. */
public enum Role {
    OWNER("Właściciel"),
    MANAGER("Kierownik"),
    OPERATOR("Operator drukarek"),
    WAREHOUSE("Magazyn"),
    SALES("Sprzedaż");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean can(Section section) {
        return section.allows(this);
    }

    public boolean may(Permission permission) {
        return permission.grantedTo(this);
    }

    public static Optional<Role> fromName(String name) {
        return Arrays.stream(values()).filter(role -> role.name().equals(name)).findFirst();
    }
}
