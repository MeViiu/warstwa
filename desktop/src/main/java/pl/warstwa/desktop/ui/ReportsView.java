package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.component.Component;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.api.dto.ManagementDtos.CodeLine;
import pl.warstwa.desktop.api.dto.ManagementDtos.Day;
import pl.warstwa.desktop.api.dto.ManagementDtos.MethodLine;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductLine;
import pl.warstwa.desktop.api.dto.ManagementDtos.SalesReport;
import pl.warstwa.desktop.api.dto.ManagementDtos.Totals;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Raport sprzedaży za wybrany okres: kwota na czysto, wpłaty i zwroty, wykres dzień po dniu,
 * najlepsze produkty, kody rabatowe, płatności online i ręczne, eksport do CSV (Excel).
 */
@Route(value = "raporty", layout = MainLayout.class)
@PageTitle("Raporty sprzedaży – Warstwa")
@RequiresSection(Section.REPORTS)
public class ReportsView extends VerticalLayout {

    static final int MAX_DAYS = 366;

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final DatePicker from = new DatePicker("Od");
    private final DatePicker to = new DatePicker("Do");
    private final Div content = new Div();

    public ReportsView(ManagementClient client, CurrentStaff staff, Clock clock, DesktopShell shell) {
        this.client = client;
        this.staff = staff;
        LocalDate today = LocalDate.now(clock.withZone(Formats.ZONE));
        to.setValue(today);
        from.setValue(today.minusDays(29));
        to.setMax(today);
        Button week = new Button("7 dni", click -> period(today.minusDays(6), today));
        Button month = new Button("30 dni", click -> period(today.minusDays(29), today));
        Button thisMonth = new Button("Ten miesiąc", click -> period(today.withDayOfMonth(1), today));
        Button show = new Button("Pokaż", click -> load());
        show.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_PRIMARY);
        Component csv = Links.download(shell, staff, "Pobierz CSV (Excel)",
                () -> "sprzedaz-" + from.getValue() + "-" + to.getValue() + ".csv", "text/csv",
                () -> client.salesReportCsv(from.getValue(), to.getValue()));
        HorizontalLayout filters = new HorizontalLayout(from, to, show, week, month, thisMonth, csv);
        filters.setAlignItems(Alignment.BASELINE);
        filters.setWrap(true);
        content.setWidthFull();
        add(new H2("Raporty sprzedaży"), filters, content);
        load();
    }

    private void period(LocalDate start, LocalDate end) {
        from.setValue(start);
        to.setValue(end);
        load();
    }

    void load() {
        String problem = problem(from.getValue(), to.getValue());
        if (problem != null) {
            Feedback.error(problem);
            return;
        }
        Feedback.load(staff, () -> client.salesReport(from.getValue(), to.getValue())).ifPresent(this::show);
    }

    static String problem(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return "Wybierz daty „od” i „do”.";
        }
        if (end.isBefore(start)) {
            return "Data „do” nie może być wcześniejsza niż „od”.";
        }
        if (start.plusDays(MAX_DAYS).isBefore(end)) {
            return "Raport obejmuje najwyżej rok.";
        }
        return null;
    }

    private void show(SalesReport report) {
        content.removeAll();
        Totals t = report.totals();
        Div tiles = new Div(tile("Na czysto", Formats.money(t.net())), tile("Wpłaty", Formats.money(t.gross())),
                tile("Zwroty", Formats.money(t.refunds()) + " (" + t.refundCount() + ")"),
                tile("Sklep", Formats.money(t.shop()) + " (" + t.shopCount() + ")"),
                tile("Druk z pliku", Formats.money(t.print()) + " (" + t.printCount() + ")"),
                tile("Średnio na zamówienie", Formats.money(t.average())),
                tile("Udzielone rabaty", Formats.money(t.discounts())));
        tiles.addClassName("tiles");
        content.add(tiles, new H3("Dzień po dniu"), chart(report.safeDays()));
        content.add(new H3("Najlepsze produkty"), grid(report.topProducts(), ProductLine.class));
        content.add(new H3("Kody rabatowe"), grid(report.discountCodes(), CodeLine.class));
        content.add(new H3("Płatności"), grid(report.methods(), MethodLine.class));
    }

    /** Słupki wpłat (sklep + druk) dla każdego dnia, w skali największego dnia. */
    private static Div chart(List<Day> days) {
        Div chart = new Div();
        chart.addClassName("bar-chart");
        BigDecimal max = days.stream().map(Day::income).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        for (Day day : days) {
            Div bar = new Div();
            bar.addClassName("bar");
            bar.getStyle().set("height", percent(day.income(), max) + "%");
            Div column = new Div(bar, new Span(day.date() == null ? "" : String.valueOf(day.date().getDayOfMonth())));
            column.addClassName("bar-column");
            column.getElement().setAttribute("title", day.date() + ": " + Formats.money(day.income())
                    + (day.refunds() != null && day.refunds().signum() > 0 ? ", zwroty " + Formats.money(day.refunds()) : ""));
            chart.add(column);
        }
        return chart;
    }

    static int percent(BigDecimal value, BigDecimal max) {
        if (value == null || max == null || max.signum() <= 0) {
            return 0;
        }
        return value.multiply(BigDecimal.valueOf(100)).divide(max, 0, RoundingMode.HALF_UP).intValue();
    }

    @SuppressWarnings("unchecked")
    private static <T> Grid<T> grid(List<T> rows, Class<T> type) {
        Grid<T> grid = new Grid<>();
        if (type == ProductLine.class) {
            Grid<ProductLine> g = (Grid<ProductLine>) grid;
            g.addColumn(ProductLine::name).setHeader("Produkt").setFlexGrow(1);
            g.addColumn(ProductLine::quantity).setHeader("Sztuk").setAutoWidth(true);
            g.addColumn(p -> Formats.money(p.value())).setHeader("Wartość").setAutoWidth(true);
        } else if (type == CodeLine.class) {
            Grid<CodeLine> g = (Grid<CodeLine>) grid;
            g.addColumn(CodeLine::code).setHeader("Kod").setFlexGrow(1);
            g.addColumn(CodeLine::uses).setHeader("Użyć").setAutoWidth(true);
            g.addColumn(c -> Formats.money(c.discount())).setHeader("Rabat").setAutoWidth(true);
            g.addColumn(c -> Formats.money(c.revenue())).setHeader("Sprzedaż z kodem").setAutoWidth(true);
        } else {
            Grid<MethodLine> g = (Grid<MethodLine>) grid;
            g.addColumn(m -> m.online() ? "Online" : "Ręcznie").setHeader("Płatność").setFlexGrow(1);
            g.addColumn(MethodLine::payments).setHeader("Wpłat").setAutoWidth(true);
            g.addColumn(m -> Formats.money(m.paid())).setHeader("Kwota").setAutoWidth(true);
            g.addColumn(MethodLine::refunds).setHeader("Zwrotów").setAutoWidth(true);
            g.addColumn(m -> Formats.money(m.refunded())).setHeader("Zwrócono").setAutoWidth(true);
        }
        grid.setItems(rows == null ? List.of() : rows);
        grid.setAllRowsVisible(true);
        grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        return grid;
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
}
