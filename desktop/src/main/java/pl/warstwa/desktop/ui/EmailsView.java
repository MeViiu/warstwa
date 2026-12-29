package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Email;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.Labels;

/** Maile do klientów: co, do kogo i kiedy poszło, z błędami wysyłki. Treść zawsze jako zwykły tekst. */
@Route(value = "maile", layout = MainLayout.class)
@PageTitle("Maile do klientów – Warstwa")
@RequiresSection(Section.EMAILS)
public class EmailsView extends SplitLayout {

    private final VerticalLayout details = new VerticalLayout();

    public EmailsView(ManagementClient client, CurrentStaff staff) {
        setSizeFull();
        setSplitterPosition(55);
        addClassName("master-detail");
        Grid<Email> grid = new Grid<>();
        grid.addColumn(e -> Formats.dateTime(e.createdAt())).setHeader("Utworzony").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Email::recipient).setHeader("Do").setAutoWidth(true);
        grid.addColumn(Email::subject).setHeader("Temat").setFlexGrow(1);
        grid.addComponentColumn(e -> Ui.badge(status(e.status()), "FAILED".equals(e.status()) ? "error"
                : "SENT".equals(e.status()) ? "success" : "contrast")).setHeader("Stan").setAutoWidth(true)
                .setFlexGrow(0);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(event -> show(event.getValue()));
        VerticalLayout master = new VerticalLayout(new H2("Maile do klientów"), grid);
        master.setSizeFull();
        details.addClassName("details");
        details.add(new Paragraph("Wybierz mail z listy."));
        addToPrimary(master);
        addToSecondary(details);
        Feedback.load(staff, client::emails).ifPresent(grid::setItems);
    }

    static String status(String status) {
        return "FAILED".equals(status) ? "Błąd wysyłki" : Labels.of(status);
    }

    private void show(Email email) {
        details.removeAll();
        if (email == null) {
            details.add(new Paragraph("Wybierz mail z listy."));
            return;
        }
        Pre body = new Pre(email.body());
        body.addClassName("email-body");
        details.add(new H2(email.subject()),
                Ui.row("Do", email.recipient()),
                Ui.row("Stan", status(email.status()) + " · prób: " + email.attempts()),
                Ui.row("Utworzony", Formats.dateTime(email.createdAt())),
                Ui.row("Wysłany", Formats.dateTime(email.sentAt())));
        if (email.lastError() != null) {
            details.add(Ui.callout("Ostatni błąd: " + email.lastError(), "warning"));
        }
        details.add(body);
    }
}
