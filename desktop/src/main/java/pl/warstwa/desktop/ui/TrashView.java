package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Kosz: produkty, materiały i kody rabatowe usunięte miękko. Przywrócić może kierownictwo,
 * usunąć na zawsze tylko właściciel (z potwierdzeniem, bo tego nie da się cofnąć).
 */
@Route(value = "kosz", layout = MainLayout.class)
@PageTitle("Kosz – Warstwa")
@RequiresSection(Section.TRASH)
public class TrashView extends VerticalLayout {

    /** Wpis kosza niezależnie od rodzaju; {@code area} to część adresu API. */
    record Entry(String area, long id, String kind, String name, Instant deletedAt) {
    }

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final boolean canDeleteForever;
    private final Grid<Entry> grid = new Grid<>();

    public TrashView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        canDeleteForever = staff.get().map(s -> s.may(Permission.DELETE_FOREVER)).orElse(false);
        setSizeFull();
        grid.addColumn(Entry::kind).setHeader("Rodzaj").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Entry::name).setHeader("Nazwa").setFlexGrow(1);
        grid.addColumn(e -> Formats.dateTime(e.deletedAt())).setHeader("W koszu od").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::actions).setHeader("").setAutoWidth(true).setFlexGrow(0);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        add(new H2("Kosz"), new Paragraph(canDeleteForever
                ? "Przywróć pozycję albo usuń ją na zawsze."
                : "Przywróć pozycję. Usunąć na zawsze może tylko właściciel."), grid);
        reload();
    }

    Component actions(Entry entry) {
        Button restore = new Button("Przywróć", click -> {
            if (Feedback.run(staff, () -> client.restore(entry.area(), entry.id()))) {
                Feedback.success("Przywrócono: " + entry.name());
                reload();
            }
        });
        restore.addThemeVariants(ButtonVariant.LUMO_SMALL);
        HorizontalLayout row = new HorizontalLayout(restore);
        if (canDeleteForever) {
            Button delete = new Button("Usuń na zawsze", click -> Forms.confirm("Usunąć na zawsze?",
                    "„" + entry.name() + "” zostanie trwale usunięte. Tego nie da się cofnąć.", "Usuń na zawsze", true,
                    () -> {
                        if (Feedback.run(staff, () -> client.deleteForever(entry.area(), entry.id()))) {
                            Feedback.success("Usunięto na zawsze: " + entry.name());
                            reload();
                        }
                    }));
            delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            row.add(delete);
        }
        return row;
    }

    private void reload() {
        List<Entry> entries = new ArrayList<>();
        Feedback.load(staff, client::productsTrash).ifPresent(list -> list.forEach(p ->
                entries.add(new Entry("products", p.id(), "Produkt", p.name(), p.deletedAt()))));
        Feedback.load(staff, client::materialsTrash).ifPresent(list -> list.forEach(m ->
                entries.add(new Entry("materials", m.id(), "Materiał", m.name(), m.deletedAt()))));
        Feedback.load(staff, client::discountsTrash).ifPresent(list -> list.forEach(d ->
                entries.add(new Entry("discount-codes", d.id(), "Kod rabatowy", d.code(), d.deletedAt()))));
        entries.sort(Comparator.comparing(Entry::kind).thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
        grid.setItems(entries);
    }
}
