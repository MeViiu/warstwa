package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ApiException;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.StaffSession;

/** Logowanie tym samym kontem co w aplikacji na telefonie. Hasło trafia tylko do serwera Warstwa. */
@Route("login")
@PageTitle("Logowanie – Warstwa")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final WarstwaClient client;
    private final CurrentStaff staff;
    private final LoginForm form = new LoginForm();

    public LoginView(WarstwaClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        addClassName("login-view");
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        form.setI18n(polish());
        form.setForgotPasswordButtonVisible(false);
        form.addLoginListener(event -> signIn(event.getUsername(), event.getPassword()));
        Paragraph hint = new Paragraph("Konto zakłada właściciel w części „Pracownicy”. Po 30 minutach trzeba zalogować się ponownie.");
        hint.addClassName("login-hint");
        add(form, hint);
    }

    void signIn(String username, String password) {
        StaffSession session;
        try {
            session = StaffSession.from(client.login(username, password));
        } catch (ApiException e) {
            showError(e.getMessage());
            return;
        } catch (IllegalArgumentException e) {
            showError("Ta wersja aplikacji nie obsługuje Twojej roli. Zaktualizuj aplikację.");
            return;
        }
        staff.signIn(session);
        getUI().ifPresent(ui -> ui.navigate(DashboardView.class));
    }

    private void showError(String message) {
        LoginI18n i18n = polish();
        i18n.getErrorMessage().setMessage(message);
        form.setI18n(i18n);
        form.setError(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (staff.get().isPresent()) {
            event.forwardTo(DashboardView.class);
        }
    }

    private static LoginI18n polish() {
        LoginI18n.Form texts = new LoginI18n.Form();
        texts.setTitle("Warstwa – pracownia");
        texts.setUsername("Login");
        texts.setPassword("Hasło");
        texts.setSubmit("Zaloguj");
        texts.setForgotPassword("Nie pamiętam hasła");
        LoginI18n.ErrorMessage errors = new LoginI18n.ErrorMessage();
        errors.setTitle("Nie udało się zalogować");
        errors.setMessage("Nieprawidłowy login lub hasło");
        errors.setUsername("Podaj login");
        errors.setPassword("Podaj hasło");
        LoginI18n i18n = new LoginI18n();
        i18n.setForm(texts);
        i18n.setErrorMessage(errors);
        return i18n;
    }
}
