package pl.warstwa.desktop.session;

import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;

import java.io.Serializable;
import java.time.Clock;
import java.time.Instant;

/**
 * Zalogowany pracownik. Token trzymamy wyłącznie w sesji po stronie serwera tej aplikacji:
 * przeglądarka zna tylko identyfikator sesji (ciasteczko HttpOnly), nigdy sam token.
 */
public record StaffSession(String token, Instant expiresAt, String username, String fullName, Role role)
        implements Serializable {

    public StaffSession {
        if (token == null || token.isBlank() || expiresAt == null || role == null) {
            throw new IllegalArgumentException("Niepełne dane logowania");
        }
    }

    /** Z odpowiedzi serwera; rola, której ta wersja aplikacji nie zna, oznacza odmowę logowania. */
    public static StaffSession from(LoginResult result) {
        Role role = Role.fromName(result.role())
                .orElseThrow(() -> new IllegalArgumentException("Nieznana rola: " + result.role()));
        return new StaffSession(result.token(), result.expiresAt(), result.username(),
                result.fullName() == null || result.fullName().isBlank() ? result.username() : result.fullName(), role);
    }

    public boolean expired(Clock clock) {
        return !clock.instant().isBefore(expiresAt);
    }

    public boolean can(Section section) {
        return role.can(section);
    }

    public boolean may(Permission permission) {
        return permission.grantedTo(role);
    }

    @Override
    public String toString() {
        return "StaffSession[" + username + ", " + role + "]";
    }
}
