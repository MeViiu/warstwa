package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import pl.warstwa.desktop.api.ApiException;
import pl.warstwa.desktop.api.SessionExpiredException;
import pl.warstwa.desktop.session.CurrentStaff;

import java.util.Optional;
import java.util.function.Supplier;

/** Wspólna obsługa wywołań serwera na ekranach: komunikat o błędzie albo powrót do logowania. */
public final class Feedback {

    private Feedback() {
    }

    /** Wynik wywołania albo pusty, gdy się nie udało (pracownik zobaczył już komunikat). */
    public static <T> Optional<T> load(CurrentStaff staff, Supplier<T> call) {
        try {
            return Optional.ofNullable(call.get());
        } catch (SessionExpiredException e) {
            staff.signOut();
            UI.getCurrent().getPage().setLocation("login");
            return Optional.empty();
        } catch (ApiException e) {
            error(e.getMessage());
            return Optional.empty();
        }
    }

    /** Działanie bez wyniku (np. przeniesienie do kosza); {@code true}, gdy się udało. */
    public static boolean run(CurrentStaff staff, Runnable call) {
        return load(staff, () -> {
            call.run();
            return Boolean.TRUE;
        }).isPresent();
    }

    public static void success(String message) {
        Notification.show(message, 3000, Notification.Position.BOTTOM_START)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void error(String message) {
        Notification.show(message, 6000, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
