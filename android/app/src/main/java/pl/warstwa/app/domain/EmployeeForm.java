package pl.warstwa.app.domain;

import java.util.Optional;
import java.util.regex.Pattern;

import pl.warstwa.app.data.remote.dto.EmployeeRequest;
import pl.warstwa.app.data.session.StaffRole;

/**
 * Dane z formularza konta pracownika. Reguły takie jak na serwerze, żeby pracownik od razu
 * zobaczył błąd; serwer sprawdza je i tak jeszcze raz.
 */
public final class EmployeeForm {

    public static final int MIN_PASSWORD_LENGTH = 12;
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,40}");

    private final boolean creating;
    private final String username;
    private final String fullName;
    private final StaffRole role;
    private final boolean active;
    private final String password;

    public EmployeeForm(boolean creating, String username, String fullName, StaffRole role, boolean active,
                        String password) {
        this.creating = creating;
        this.username = username == null ? "" : username.trim();
        this.fullName = fullName == null ? "" : fullName.trim();
        this.role = role;
        this.active = active;
        this.password = password == null ? "" : password;
    }

    /** Pusty wynik oznacza poprawne dane; w przeciwnym razie komunikat dla użytkownika. */
    public Optional<String> validate() {
        if (creating && !USERNAME.matcher(username).matches()) {
            return Optional.of("Login: 3–40 znaków, małe litery, cyfry, kropka, myślnik lub podkreślenie");
        }
        if (fullName.isEmpty()) {
            return Optional.of("Podaj imię i nazwisko");
        }
        if (role == null) {
            return Optional.of("Wybierz rolę");
        }
        boolean passwordRequired = creating || !password.isEmpty();
        if (passwordRequired && password.length() < MIN_PASSWORD_LENGTH) {
            return Optional.of("Hasło musi mieć co najmniej " + MIN_PASSWORD_LENGTH + " znaków");
        }
        return Optional.empty();
    }

    public EmployeeRequest toRequest() {
        return new EmployeeRequest(username, fullName, role.name(), active, password.isEmpty() ? null : password);
    }
}
