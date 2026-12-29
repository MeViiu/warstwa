package pl.warstwa.desktop.session;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import org.springframework.stereotype.Component;
import pl.warstwa.desktop.api.TokenSource;

import java.time.Clock;
import java.util.Optional;

/** Pracownik zalogowany w bieżącej sesji przeglądarki. */
@Component
public class CurrentStaff implements TokenSource {

    private final Clock clock;

    public CurrentStaff(Clock clock) {
        this.clock = clock;
    }

    /** Pracownik z ważnym tokenem; po jego wygaśnięciu sesja jest czyszczona. */
    public Optional<StaffSession> get() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        if (!session.hasLock()) {
            // Pobieranie plików (model, CSV, zdjęcia) idzie osobnym zapytaniem, bez blokady sesji.
            session.lock();
            try {
                return read(session);
            } finally {
                session.unlock();
            }
        }
        return read(session);
    }

    private Optional<StaffSession> read(VaadinSession session) {
        StaffSession staff = session.getAttribute(StaffSession.class);
        if (staff != null && staff.expired(clock)) {
            session.setAttribute(StaffSession.class, null);
            return Optional.empty();
        }
        return Optional.ofNullable(staff);
    }

    /**
     * Zapisuje pracownika po udanym logowaniu. Najpierw nadaje sesji nowy identyfikator, żeby nikt,
     * kto znał identyfikator sprzed logowania, nie przejął zalogowanej sesji.
     */
    public void signIn(StaffSession staff) {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request != null) {
            VaadinService.reinitializeSession(request);
        }
        VaadinSession.getCurrent().setAttribute(StaffSession.class, staff);
    }

    /** Wylogowanie: koniec sesji HTTP, więc token znika z pamięci aplikacji. */
    public void signOut() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(StaffSession.class, null);
            session.getSession().invalidate();
        }
    }

    @Override
    public Optional<String> token() {
        return get().map(StaffSession::token);
    }
}
