package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.component.Component;
import pl.warstwa.desktop.api.ApiProperties;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.api.WarstwaClient;
import com.vaadin.flow.component.html.Image;
import pl.warstwa.desktop.api.dto.StaffDtos.PlateInfo;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintCosts;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintRequest;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.BambuStudio;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.PrintStatus;

import java.io.ByteArrayInputStream;
import java.util.List;

/**
 * Zlecenia druku z plików klientów. Na komputerze operator otwiera model prosto w Bambu Studio
 * (albo pobiera plik) i widzi, którą płytę projektu klient zamówił.
 */
@Route(value = "zlecenia-druku", layout = MainLayout.class)
@PageTitle("Zlecenia druku – Warstwa")
@RequiresSection(Section.PRINT_REQUESTS)
public class PrintRequestsView extends SplitLayout {

    private final WarstwaClient client;
    private final CurrentStaff staff;
    private final ApiProperties api;
    private final DesktopShell shell;
    private final Grid<PrintRequest> grid = new Grid<>();
    private final Checkbox onlyOpen = new Checkbox("Tylko do zrobienia", true);
    private final VerticalLayout details = new VerticalLayout();
    private List<PrintRequest> all = List.of();

    public PrintRequestsView(WarstwaClient client, CurrentStaff staff, ApiProperties api, DesktopShell shell) {
        this.shell = shell;
        this.client = client;
        this.staff = staff;
        this.api = api;
        setSizeFull();
        setSplitterPosition(48);
        addClassName("master-detail");

        grid.addColumn(PrintRequest::number).setHeader("Numer").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(r -> Formats.dateTime(r.orderedAt())).setHeader("Zamówione").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(PrintRequest::customerName).setHeader("Klient").setFlexGrow(1);
        grid.addComponentColumn(r -> statusBadge(PrintStatus.of(r.status()))).setHeader("Status").setAutoWidth(true)
                .setFlexGrow(0);
        grid.addColumn(r -> r.singlePlate() ? "płyta " + r.plate() : "").setHeader("Płyta").setAutoWidth(true)
                .setFlexGrow(0);
        grid.addColumn(r -> Formats.money(r.total())).setHeader("Razem").setAutoWidth(true).setFlexGrow(0);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(event -> showDetails(event.getValue()));
        onlyOpen.addValueChangeListener(event -> applyFilter());
        Button refresh = new Button("Odśwież", VaadinIcon.REFRESH.create(), click -> reload(null));

        HorizontalLayout tools = new HorizontalLayout(new H2("Zlecenia druku"), onlyOpen, refresh);
        tools.setAlignItems(Alignment.BASELINE);
        VerticalLayout master = new VerticalLayout(tools, grid);
        master.setSizeFull();
        master.setPadding(true);
        details.addClassName("details");
        details.add(new Paragraph("Wybierz zlecenie z listy."));
        addToPrimary(master);
        addToSecondary(details);
        reload(null);
    }

    private void reload(Long select) {
        Feedback.load(staff, client::printRequests).ifPresent(list -> {
            all = list;
            applyFilter();
            if (select != null) {
                all.stream().filter(r -> r.id() == select).findFirst().ifPresent(grid::select);
            }
        });
    }

    private void applyFilter() {
        grid.setItems(all.stream().filter(r -> !onlyOpen.getValue() || PrintStatus.of(r.status()).open()).toList());
    }

    private void showDetails(PrintRequest request) {
        details.removeAll();
        if (request == null) {
            details.add(new Paragraph("Wybierz zlecenie z listy."));
            return;
        }
        PrintStatus status = PrintStatus.of(request.status());
        HorizontalLayout head = new HorizontalLayout(new H2(request.number()), statusBadge(status));
        head.setAlignItems(Alignment.CENTER);
        details.add(head, modelSection(request), customerSection(request), costSection(request),
                statusSection(request, status));
        if (request.paid()) {
            boolean canRefund = staff.get().map(s -> s.may(Permission.REFUND)).orElse(false);
            Feedback.load(staff, () -> client.printRefunds(request.id())).ifPresent(refunds -> details.add(
                    RefundDialog.section(refunds, request.refundable(), canRefund, () -> refund(request, status))));
        }
    }

    private Div modelSection(PrintRequest r) {
        Div section = Ui.section("Model");
        if (r.singlePlate()) {
            section.add(Ui.callout("Klient zamówił tylko: " + BambuStudio.plateLabel(r.plate(), r.plateName(), r.plateCount())
                    + ". Plik zawiera cały projekt – w Bambu Studio pokrój i wydrukuj tylko tę płytę.", "warning"));
        }
        Div thumbnails = plateThumbnails(r);
        if (thumbnails != null) {
            section.add(thumbnails);
        }
        Button bambu = new Button("Otwórz w Bambu Studio", VaadinIcon.EXTERNAL_LINK.create(), click -> openInBambu(r));
        bambu.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Component download = Links.download(shell, staff, "Pobierz plik", () -> r.number() + "-" + r.fileName(),
                "application/octet-stream", () -> client.model(r.id()));
        HorizontalLayout actions = new HorizontalLayout(bambu, download);
        actions.setAlignItems(Alignment.CENTER);
        section.add(actions,
                Ui.row("Plik", r.fileName()),
                Ui.row("Do druku", BambuStudio.plateLabel(r.plate(), r.plateName(), r.plateCount())),
                Ui.row("Opcje", r.material() + " · " + quality(r.quality()) + " · wypełnienie " + r.infill() + "% · "
                        + r.quantity() + " szt." + (r.scale() == 100 ? "" : " · skala " + r.scale() + "%")),
                Ui.row("Kolor", Formats.text(r.color())),
                Ui.row("Wymiary", Formats.size(r.sizeX(), r.sizeY(), r.sizeZ())),
                Ui.row("Objętość", Formats.number(r.volumeCm3()) + " cm³ · części: " + r.parts()
                        + " · trójkątów: " + r.triangles()));
        return section;
    }

    /** Podglądy płyt do wydruku (z pliku klienta, przygotowane przez serwer); null, gdy żadnej nie ma. */
    Div plateThumbnails(PrintRequest r) {
        List<PlateInfo> plates = r.platesToPrint().stream().filter(PlateInfo::thumbnail).toList();
        if (plates.isEmpty()) {
            return null;
        }
        Div strip = new Div();
        strip.addClassNames("plate-thumbs", plates.size() == 1 ? "single" : "many");
        for (PlateInfo plate : plates) {
            String label = BambuStudio.plateLabel(plate.number(), plate.name(), 0);
            Image image = new Image(DownloadHandler.fromInputStream(event -> {
                byte[] png = client.plateThumbnail(r.id(), plate.number());
                return new DownloadResponse(new ByteArrayInputStream(png), "plyta-" + plate.number() + ".png",
                        "image/png", png.length);
            }), "Podgląd: " + label);
            Div card = new Div(image, new com.vaadin.flow.component.html.Span(label + " · części: " + plate.parts()));
            card.addClassName("plate-thumb");
            strip.add(card);
        }
        return strip;
    }

    private Div customerSection(PrintRequest r) {
        Component email = Links.email(shell, r.customerEmail());
        return Ui.section("Klient",
                Ui.row("Imię i nazwisko", Formats.text(r.customerName())),
                Ui.row("E-mail", email),
                Ui.row("Telefon", Formats.text(r.customerPhone())),
                Ui.row("Dostawa", delivery(r)),
                Ui.row("Uwagi klienta", Formats.text(r.notes())),
                Ui.row("Język maili", r.inEnglish() ? "angielski – klient dostaje maile po angielsku" : "polski"));
    }

    private Div costSection(PrintRequest r) {
        PrintCosts q = r.quote();
        Div section = Ui.section("Koszty i cena");
        if (q != null) {
            section.add(Ui.row("Filament / czas na sztukę", Formats.number(q.gramsPerPiece()) + " g · "
                            + Formats.hours(q.hoursPerPiece())),
                    Ui.row("Materiał / prąd / maszyna", Formats.money(q.materialCost()) + " · "
                            + Formats.money(q.energyCost()) + " · " + Formats.money(q.machineCost())),
                    Ui.row("Robocizna / marża", Formats.money(q.labourCost()) + " · " + Formats.money(q.margin())),
                    Ui.row("Cena wydruku", Formats.money(q.price()) + (q.minimumApplied() ? " (cena minimalna)" : "")));
        }
        section.add(Ui.row("Dostawa", Formats.money(r.shippingPrice())));
        if (r.discountCode() != null) {
            section.add(Ui.row("Rabat " + r.discountCode(), "−" + Formats.money(r.discountAmount())));
        }
        section.add(Ui.row("Razem", Formats.money(r.total())),
                Ui.row("Płatność", r.paid() ? "opłacone " + Formats.dateTime(r.paidAt()) : "nieopłacone"));
        return section;
    }

    private Div statusSection(PrintRequest r, PrintStatus status) {
        Div section = Ui.section("Status",
                Ui.row("Ostatnia zmiana", Formats.text(r.statusChangedBy()) + " · " + Formats.dateTime(r.statusChangedAt())),
                Ui.row("Notatka dla klienta", Formats.text(r.staffNote())));
        if (status.next().isEmpty()) {
            return section;
        }
        TextArea note = new TextArea("Notatka dla klienta (trafi do maila)");
        note.setMaxLength(500);
        note.setWidthFull();
        HorizontalLayout buttons = new HorizontalLayout();
        for (PrintStatus next : status.next()) {
            Button button = new Button(next.action(), click -> changeStatus(r, next, note.getValue()));
            if (next == status.next().get(0)) {
                button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            }
            if (next == PrintStatus.REJECTED || next == PrintStatus.CANCELLED) {
                button.addThemeVariants(ButtonVariant.LUMO_ERROR);
            }
            buttons.add(button);
        }
        section.add(note, buttons);
        return section;
    }

    private void refund(PrintRequest request, PrintStatus status) {
        RefundDialog.open("Zwrot: " + request.number(), request.refundable(),
                status.next().contains(PrintStatus.CANCELLED) ? "Anuluj też zlecenie" : null,
                refund -> Feedback.load(staff, () -> client.refundPrint(request.id(), refund)).map(done -> {
                    Feedback.success("Zwrócono " + Formats.money(done.amount()) + " za " + request.number());
                    reload(request.id());
                    return true;
                }).orElse(false));
    }

    void changeStatus(PrintRequest request, PrintStatus next, String note) {
        if (next.needsNote() && (note == null || note.isBlank())) {
            Feedback.error("Podaj klientowi powód odrzucenia w notatce.");
            return;
        }
        Feedback.load(staff, () -> client.changePrintStatus(request.id(), next.name(), note)).ifPresent(changed -> {
            Feedback.success("Zlecenie " + changed.number() + ": " + PrintStatus.of(changed.status()).label());
            reload(changed.id());
        });
    }

    /** Krótkotrwały link do pliku i adres bambustudio://, który system przekazuje Bambu Studio. */
    void openInBambu(PrintRequest request) {
        Feedback.load(staff, () -> client.modelLink(request.id())).ifPresent(link -> {
            String open = BambuStudio.openLink(api.publicAddress(link.path()));
            if (shell.isNative()) {
                shell.openExternal(java.net.URI.create(open));
            } else {
                getUI().ifPresent(ui -> ui.getPage().executeJs("window.location.href = $0", open));
            }
            Feedback.success("Otwieram " + link.fileName() + " w Bambu Studio. Link działa 15 minut.");
        });
    }

    private static com.vaadin.flow.component.html.Span statusBadge(PrintStatus status) {
        return Ui.badge(status.label(), status.badge());
    }

    private static String quality(String quality) {
        return switch (quality == null ? "" : quality) {
            case "DRAFT" -> "szybka 0,28 mm";
            case "FINE" -> "dokładna 0,12 mm";
            default -> "standard 0,20 mm";
        };
    }

    private static String delivery(PrintRequest r) {
        return switch (r.shippingMethod() == null ? "" : r.shippingMethod()) {
            case "PARCEL_LOCKER" -> "Paczkomat " + Formats.text(r.lockerCode());
            case "COURIER" -> "Kurier: " + Formats.text(r.address());
            case "PICKUP" -> "Odbiór osobisty";
            default -> "–";
        };
    }
}
