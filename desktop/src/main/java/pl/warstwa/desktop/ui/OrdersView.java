package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.api.dto.StaffDtos.Order;
import pl.warstwa.desktop.api.dto.StaffDtos.OrderItem;
import pl.warstwa.desktop.api.dto.StaffDtos.StatusChange;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.OrderStatus;

import java.util.List;
import java.util.stream.Collectors;

/** Zamówienia ze sklepu: lista, pozycje z napisami klientów, historia i zmiana statusu. */
@Route(value = "zamowienia", layout = MainLayout.class)
@PageTitle("Zamówienia – Warstwa")
@RequiresSection(Section.ORDERS)
public class OrdersView extends SplitLayout {

    private final WarstwaClient client;
    private final CurrentStaff staff;
    private final Grid<Order> grid = new Grid<>();
    private final Checkbox onlyOpen = new Checkbox("Tylko do realizacji", true);
    private final VerticalLayout details = new VerticalLayout();
    private List<Order> all = List.of();

    private final DesktopShell shell;

    public OrdersView(WarstwaClient client, CurrentStaff staff, DesktopShell shell) {
        this.shell = shell;
        this.client = client;
        this.staff = staff;
        setSizeFull();
        setSplitterPosition(52);
        addClassName("master-detail");

        grid.addColumn(Order::number).setHeader("Numer").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(o -> Formats.dateTime(o.createdAt())).setHeader("Data").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Order::customerName).setHeader("Klient").setAutoWidth(true);
        grid.addColumn(OrdersView::summary).setHeader("Pozycje").setFlexGrow(1);
        grid.addComponentColumn(o -> badge(OrderStatus.of(o.status()))).setHeader("Status").setAutoWidth(true)
                .setFlexGrow(0);
        grid.addColumn(o -> Formats.money(o.total())).setHeader("Razem").setAutoWidth(true).setFlexGrow(0);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(event -> showDetails(event.getValue()));
        onlyOpen.addValueChangeListener(event -> applyFilter());
        Button refresh = new Button("Odśwież", VaadinIcon.REFRESH.create(), click -> reload(null));

        HorizontalLayout tools = new HorizontalLayout(new H2("Zamówienia"), onlyOpen, refresh);
        tools.setAlignItems(Alignment.BASELINE);
        VerticalLayout master = new VerticalLayout(tools, grid);
        master.setSizeFull();
        details.addClassName("details");
        details.add(new Paragraph("Wybierz zamówienie z listy."));
        addToPrimary(master);
        addToSecondary(details);
        reload(null);
    }

    /** „1 × Brelok „Zoë”, 2 × Doniczka”. */
    static String summary(Order order) {
        return order.safeItems().stream()
                .map(item -> item.quantity() + " × " + item.productName()
                        + (item.hasPersonalization() ? " „" + item.personalization() + "”" : ""))
                .collect(Collectors.joining(", "));
    }

    private void reload(Long select) {
        Feedback.load(staff, client::orders).ifPresent(list -> {
            all = list;
            applyFilter();
            if (select != null) {
                all.stream().filter(o -> o.id() == select).findFirst().ifPresent(grid::select);
            }
        });
    }

    private void applyFilter() {
        grid.setItems(all.stream().filter(o -> !onlyOpen.getValue() || OrderStatus.of(o.status()).open()).toList());
    }

    private void showDetails(Order selected) {
        details.removeAll();
        if (selected == null) {
            details.add(new Paragraph("Wybierz zamówienie z listy."));
            return;
        }
        Feedback.load(staff, () -> client.order(selected.id())).ifPresent(this::show);
    }

    private void show(Order order) {
        OrderStatus status = OrderStatus.of(order.status());
        HorizontalLayout head = new HorizontalLayout(new H2(order.number()), badge(status));
        head.setAlignItems(Alignment.CENTER);
        Div items = Ui.section("Pozycje");
        for (OrderItem item : order.safeItems()) {
            Div line = new Div(new Span(item.quantity() + " × " + item.productName()),
                    new Span(Formats.money(item.lineTotal())));
            line.addClassName("order-line");
            items.add(line);
            if (item.hasPersonalization()) {
                Span text = new Span("Napis: „" + item.personalization() + "”");
                text.addClassName("personal-text");
                items.add(text);
            }
        }
        if (order.discountCode() != null) {
            items.add(Ui.row("Rabat " + order.discountCode(), "−" + Formats.money(order.discountAmount())));
        }
        items.add(Ui.row("Razem", Formats.money(order.total())));
        if (order.refundedAmount() != null && order.refundedAmount().signum() > 0) {
            items.add(Ui.row("Zwrócono", Formats.money(order.refundedAmount())));
        }
        Div customer = Ui.section("Klient",
                Ui.row("Imię i nazwisko", Formats.text(order.customerName())),
                Ui.row("E-mail", Links.email(shell, order.customerEmail())),
                Ui.row("Język maili", order.inEnglish() ? "angielski" : "polski"));
        Div history = Ui.section("Historia");
        for (StatusChange change : order.safeHistory()) {
            history.add(Ui.row(Formats.dateTime(change.changedAt()),
                    OrderStatus.of(change.toStatus()).label() + " · " + Formats.text(change.changedBy())));
        }
        details.add(head, items, customer, actions(order, status));
        boolean canRefund = staff.get().map(s -> s.may(Permission.REFUND)).orElse(false);
        Feedback.load(staff, () -> client.orderRefunds(order.id())).ifPresent(refunds -> details.add(
                RefundDialog.section(refunds, order.refundable(), canRefund, () -> refund(order, status))));
        details.add(history);
    }

    private Div actions(Order order, OrderStatus status) {
        Div section = Ui.section("Zmień status");
        if (status.next().isEmpty()) {
            section.add(new Paragraph("Zamówienie jest zamknięte."));
            return section;
        }
        HorizontalLayout buttons = new HorizontalLayout();
        for (OrderStatus next : status.next()) {
            Button button = new Button(next.action(), click -> changeStatus(order, next));
            button.addThemeVariants(next == OrderStatus.CANCELLED ? ButtonVariant.LUMO_ERROR : ButtonVariant.LUMO_PRIMARY);
            buttons.add(button);
        }
        section.add(buttons);
        return section;
    }

    private void refund(Order order, OrderStatus status) {
        RefundDialog.open("Zwrot: " + order.number(), order.refundable(),
                status.next().contains(OrderStatus.CANCELLED) ? "Anuluj też zamówienie (towar wraca na stan)" : null,
                refund -> Feedback.load(staff, () -> client.refundOrder(order.id(), refund)).map(done -> {
                    Feedback.success("Zwrócono " + Formats.money(done.amount()) + " za " + order.number());
                    reload(order.id());
                    return true;
                }).orElse(false));
    }

    void changeStatus(Order order, OrderStatus next) {
        Feedback.load(staff, () -> client.changeOrderStatus(order.id(), next.name())).ifPresent(changed -> {
            Feedback.success("Zamówienie " + changed.number() + ": " + OrderStatus.of(changed.status()).label());
            reload(changed.id());
        });
    }

    private static Span badge(OrderStatus status) {
        return Ui.badge(status.label(), status.badge());
    }
}
