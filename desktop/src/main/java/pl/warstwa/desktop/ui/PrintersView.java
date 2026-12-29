package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.AmsSlot;
import pl.warstwa.desktop.api.dto.ManagementDtos.PrinterStatus;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.Labels;

import java.util.List;
import java.util.regex.Pattern;

/** Drukarki Bambu Lab: stan, postęp druku, temperatury i sloty AMS z filamentem z magazynu. Co 15 s. */
@Route(value = "drukarki", layout = MainLayout.class)
@PageTitle("Drukarki – Warstwa")
@RequiresSection(Section.PRINTERS)
public class PrintersView extends VerticalLayout {

    static final int REFRESH_MILLIS = 15_000;
    private static final Pattern HEX = Pattern.compile("#?[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?");

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final Div cards = new Div();
    private Registration polling;

    public PrintersView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        cards.addClassName("printer-cards");
        add(new H2("Drukarki"), cards);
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

    private void refresh() {
        Feedback.load(staff, client::printers).ifPresent(this::show);
    }

    private void show(List<PrinterStatus> printers) {
        cards.removeAll();
        if (printers.isEmpty()) {
            cards.add(new Paragraph("Brak drukarek. Drukarki dodaje właściciel."));
        }
        for (PrinterStatus status : printers) {
            Div card = new Div();
            card.addClassName("printer-card");
            String variant = switch (status.state() == null ? "" : status.state()) {
                case "FAILED", "OFFLINE" -> "error";
                case "RUNNING", "PREPARING" -> "success";
                default -> "contrast";
            };
            card.add(new H3(status.printer().name() + " · " + Formats.text(status.printer().model())),
                    Ui.badge(Labels.of(status.state()), variant));
            if ("RUNNING".equals(status.state()) || "PAUSED".equals(status.state())) {
                ProgressBar progress = new ProgressBar(0, 100, Math.max(0, Math.min(100, status.progressPercent())));
                card.add(new Paragraph(Formats.text(status.jobName())), progress,
                        new Paragraph(status.progressPercent() + "% · warstwa " + status.layer() + "/" + status.totalLayers()
                                + " · zostało " + remaining(status.remainingMinutes())));
            }
            card.add(new Paragraph("Dysza " + Math.round(status.nozzleTemperature()) + " °C · stół "
                    + Math.round(status.bedTemperature()) + " °C"));
            Div slots = new Div();
            slots.addClassName("ams-slots");
            for (AmsSlot slot : status.safeAms()) {
                slots.add(slot(slot));
            }
            card.add(slots);
            cards.add(card);
        }
    }

    private static Div slot(AmsSlot slot) {
        Span swatch = new Span();
        swatch.addClassName("swatch");
        String color = color(slot.colorHex());
        if (color != null) {
            swatch.getStyle().set("background", color);
        }
        String stock = slot.stockFilamentName() == null ? "brak w magazynie"
                : slot.stockFilamentName() + " (" + Formats.number(slot.stockFilamentGrams()) + " g)";
        Div div = new Div(swatch, new Span(Formats.text(slot.material()) + " · " + remainder(slot.remainPercent())),
                new Span(stock));
        div.addClassName("ams-slot");
        if (slot.low()) {
            div.addClassName("low");
        }
        if (slot.active()) {
            div.addClassName("active");
        }
        return div;
    }

    /** Kolor z drukarki jako bezpieczna wartość CSS (tylko cyfry szesnastkowe), inaczej brak koloru. */
    static String color(String hex) {
        if (hex == null || !HEX.matcher(hex).matches()) {
            return null;
        }
        String digits = hex.startsWith("#") ? hex.substring(1) : hex;
        return "#" + digits.substring(0, 6);
    }

    /** AMS podaje -1, gdy nie zna ilości (np. szpula bez RFID). */
    static String remainder(int percent) {
        return percent < 0 ? "ilość nieznana" : percent + "%";
    }

    static String remaining(int minutes) {
        return minutes < 60 ? minutes + " min" : (minutes / 60) + " h " + (minutes % 60) + " min";
    }
}
