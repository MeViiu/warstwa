package pl.warstwa.desktop.ui;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.StaffSession;

import java.util.Optional;

/**
 * Pilnuje każdego przejścia między ekranami: bez logowania tylko ekran logowania, a ekran części,
 * której rola nie obsługuje, przekierowuje na pulpit. Ekran bez {@link RequiresSection} jest niedostępny.
 */
@Component
public class AccessGuard implements VaadinServiceInitListener {

    static final java.util.Locale POLISH = java.util.Locale.forLanguageTag("pl-PL");

    private final CurrentStaff staff;

    public AccessGuard(CurrentStaff staff) {
        this.staff = staff;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(init -> {
            // Polskie formaty w polach (przecinek dziesiętny, daty dd.MM.rrrr).
            init.getUI().setLocale(POLISH);
            init.getUI().addBeforeEnterListener(this::check);
        });
    }

    void check(BeforeEnterEvent event) {
        Class<?> target = event.getNavigationTarget();
        if (target == LoginView.class) {
            return;
        }
        Optional<StaffSession> current = staff.get();
        if (current.isEmpty()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        RequiresSection section = target.getAnnotation(RequiresSection.class);
        if (section == null || !current.get().can(section.value())) {
            event.rerouteTo(DashboardView.class);
        }
    }
}
