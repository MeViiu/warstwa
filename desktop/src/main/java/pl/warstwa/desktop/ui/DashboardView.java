package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.StaffDtos.Alert;
import pl.warstwa.desktop.api.dto.StaffDtos.Dashboard;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;

import java.time.Instant;

/** Pulpit: sprzedaż z dzisiaj, zamówienia do realizacji, drukarki, braki i alerty. Odświeża się co 30 s. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Pulpit – Warstwa")
@RequiresSection(Section.DASHBOARD)
public class DashboardView extends VerticalLayout {

    static final int REFRESH_MILLIS = 30_000;

    private final WarstwaClient client;
    private final CurrentStaff staff;
    private final Div tiles = new Div();
    private final Div alerts = new Div();
    private final Span updated = new Span();
    private Registration polling;

    public DashboardView(WarstwaClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        addClassName("dashboard");
        tiles.addClassName("tiles");
        alerts.addClassName("alerts");
        updated.addClassName("muted");
        add(new H2("Pulpit"), tiles, new H2("Alerty"), alerts, updated);
        refresh();
    }

    @Override
    protected void onAttach(AttachEvent event) {
        event.getUI().setPollInterval(REFRESH_MILLIS);
        polling = event.getUI().addPollListener(poll -> refresh());
    }

    @Override
    protected void onDetach(DetachEvent event) {
        event.getUI().setPollInterval(-1);
        if (polling != null) {
            polling.remove();
        }
    }

    void refresh() {
        Feedback.load(staff, client::dashboard).ifPresent(this::show);
    }

    private void show(Dashboard dashboard) {
        tiles.removeAll();
        if (dashboard.salesToday() != null) {
            tiles.add(tile("Sprzedaż dzisiaj", Formats.money(dashboard.salesToday())));
        }
        if (dashboard.ordersToHandle() != null) {
            tiles.add(tile("Zamówienia do realizacji", String.valueOf(dashboard.ordersToHandle())));
        }
        if (dashboard.printersTotal() != null) {
            tiles.add(tile("Pracujące drukarki", dashboard.printersRunning() + " z " + dashboard.printersTotal()));
        }
        if (dashboard.lowMaterials() != null) {
            tiles.add(tile("Braki w magazynie", String.valueOf(dashboard.lowMaterials())));
        }
        alerts.removeAll();
        if (dashboard.safeAlerts().isEmpty()) {
            alerts.add(new Paragraph("Wszystko w porządku – brak alertów."));
        }
        for (Alert alert : dashboard.safeAlerts()) {
            Div row = new Div(Ui.badge(severity(alert.severity()), variant(alert.severity())), new Span(alert.message()));
            row.addClassName("alert-row");
            alerts.add(row);
        }
        updated.setText("Odświeżono o " + Formats.time(Instant.now()) + ". Pulpit odświeża się sam co 30 sekund.");
    }

    private static Div tile(String label, String value) {
        Span number = new Span(value);
        number.addClassName("tile-value");
        Span name = new Span(label);
        name.addClassName("tile-label");
        Div tile = new Div(number, name);
        tile.addClassName("tile");
        return tile;
    }

    static String severity(String severity) {
        return switch (severity == null ? "" : severity) {
            case "CRITICAL" -> "Pilne";
            case "WARNING" -> "Uwaga";
            default -> "Info";
        };
    }

    private static String variant(String severity) {
        return switch (severity == null ? "" : severity) {
            case "CRITICAL" -> "error";
            case "WARNING" -> "contrast";
            default -> "";
        };
    }
}
