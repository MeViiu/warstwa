package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseOrder;
import pl.warstwa.desktop.api.dto.ManagementDtos.Suggestion;
import pl.warstwa.desktop.api.dto.ManagementDtos.Supplier;
import pl.warstwa.desktop.api.dto.ManagementDtos.SupplierRequest;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.PurchaseStatus;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Dostawy: materiały poniżej progu z sugerowaną ilością, „Zamów braki” u wybranego albo nowego dostawcy
 * i prowadzenie zamówień (wysłanie, przyjęcie dostawy – towar sam wchodzi na stan – albo anulowanie).
 */
@Route(value = "dostawy", layout = MainLayout.class)
@PageTitle("Dostawy – Warstwa")
@RequiresSection(Section.PURCHASING)
public class PurchasingView extends VerticalLayout {

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final Grid<Suggestion> suggestions = new Grid<>();
    private final Grid<PurchaseOrder> orders = new Grid<>();
    private final Button orderShortages = new Button("Zamów braki");
    private final Paragraph noShortages = new Paragraph("Wszystkie materiały są powyżej progu – nic nie trzeba zamawiać.");

    public PurchasingView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        boolean prices = staff.get().map(s -> s.may(Permission.SEE_PURCHASE_PRICES)).orElse(false);
        suggestions.addColumn(Suggestion::materialName).setHeader("Materiał").setFlexGrow(1);
        suggestions.addColumn(s -> Formats.number(s.inStock()) + " " + s.unit()).setHeader("Stan").setAutoWidth(true);
        suggestions.addColumn(s -> Formats.number(s.minQuantity()) + " " + s.unit()).setHeader("Próg").setAutoWidth(true);
        suggestions.addColumn(s -> Formats.number(s.suggestedQuantity()) + " " + s.unit()).setHeader("Zamówić")
                .setAutoWidth(true);
        suggestions.setAllRowsVisible(true);
        suggestions.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);

        orders.addColumn(PurchaseOrder::number).setHeader("Numer").setAutoWidth(true).setFlexGrow(0);
        orders.addColumn(o -> Formats.dateTime(o.createdAt())).setHeader("Utworzone").setAutoWidth(true).setFlexGrow(0);
        orders.addColumn(PurchaseOrder::supplierName).setHeader("Dostawca").setAutoWidth(true);
        orders.addColumn(PurchasingView::lines).setHeader("Pozycje").setFlexGrow(1);
        if (prices) {
            orders.addColumn(o -> Formats.money(o.total())).setHeader("Wartość").setAutoWidth(true).setFlexGrow(0);
        }
        orders.addComponentColumn(o -> {
            PurchaseStatus status = PurchaseStatus.of(o.status());
            return Ui.badge(status.label(), status.badge());
        }).setHeader("Status").setAutoWidth(true).setFlexGrow(0);
        orders.addComponentColumn(this::actions).setAutoWidth(true).setFlexGrow(0);
        orders.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        orders.setAllRowsVisible(true);

        orderShortages.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        orderShortages.addClickListener(click -> chooseSupplier());
        HorizontalLayout head = new HorizontalLayout(new H3("Braki w magazynie"), orderShortages);
        head.setAlignItems(Alignment.BASELINE);
        add(new H2("Dostawy"), head, noShortages, suggestions, new H3("Zamówienia u dostawców"), orders);
        reload();
    }

    static String lines(PurchaseOrder order) {
        return order.safeLines().stream()
                .map(line -> Formats.number(line.quantity()) + " " + line.unit() + " " + line.materialName())
                .collect(Collectors.joining(", "));
    }

    private Component actions(PurchaseOrder order) {
        HorizontalLayout row = new HorizontalLayout();
        for (PurchaseStatus next : PurchaseStatus.of(order.status()).next()) {
            Button button = new Button(next.action(), click -> change(order, next));
            button.addThemeVariants(ButtonVariant.LUMO_SMALL,
                    next == PurchaseStatus.CANCELLED ? ButtonVariant.LUMO_ERROR : ButtonVariant.LUMO_PRIMARY);
            row.add(button);
        }
        return row;
    }

    private void change(PurchaseOrder order, PurchaseStatus next) {
        Runnable apply = () -> Feedback.load(staff, () -> client.changePurchaseStatus(order.id(), next.name()))
                .ifPresent(changed -> {
                    Feedback.success(changed.number() + ": " + PurchaseStatus.of(changed.status()).label());
                    reload();
                });
        if (next == PurchaseStatus.RECEIVED) {
            Forms.confirm("Przyjąć dostawę?", "Towar z zamówienia " + order.number() + " wejdzie na stan magazynu.",
                    "Przyjmij dostawę", false, apply);
        } else if (next == PurchaseStatus.CANCELLED) {
            Forms.confirm("Anulować zamówienie?", "Zamówienie " + order.number() + " zostanie anulowane.",
                    "Anuluj zamówienie", true, apply);
        } else {
            apply.run();
        }
    }

    /** „Zamów braki”: istniejący dostawca z listy albo nowy (nazwa wystarczy). */
    void chooseSupplier() {
        List<Supplier> known = Feedback.load(staff, client::suppliers).orElse(List.of());
        ComboBox<Supplier> supplier = new ComboBox<>("Dostawca");
        supplier.setItems(known);
        supplier.setItemLabelGenerator(Supplier::name);
        supplier.setWidthFull();
        TextField newName = Forms.text("…albo nowy dostawca: nazwa", 120, null);
        EmailField email = new EmailField("E-mail nowego dostawcy");
        email.setWidthFull();
        TextField phone = Forms.text("Telefon nowego dostawcy", 20, null);
        FormLayout form = new FormLayout(new Paragraph("Szkic zamówienia obejmie wszystkie braki z listy."), supplier,
                newName, email, phone);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        Forms.dialog("Zamów braki", form, "Utwórz zamówienie", () -> {
            Long supplierId = supplier.getValue() == null ? null : supplier.getValue().id();
            if (supplierId == null) {
                if (newName.getValue().isBlank()) {
                    Feedback.error("Wybierz dostawcę z listy albo wpisz nazwę nowego.");
                    return false;
                }
                supplierId = Feedback.load(staff, () -> client.createSupplier(new SupplierRequest(
                        newName.getValue().trim(), Forms.blankToNull(email.getValue()),
                        Forms.blankToNull(phone.getValue()), null))).map(Supplier::id).orElse(null);
                if (supplierId == null) {
                    return false;
                }
            }
            long chosen = supplierId;
            return Feedback.load(staff, () -> client.orderShortages(chosen)).map(created -> {
                Feedback.success("Utworzono szkic " + created.number() + " u " + created.supplierName());
                reload();
                return true;
            }).orElse(false);
        });
    }

    private void reload() {
        Feedback.load(staff, client::purchaseSuggestions).ifPresent(list -> {
            suggestions.setItems(list);
            suggestions.setVisible(!list.isEmpty());
            noShortages.setVisible(list.isEmpty());
            orderShortages.setEnabled(!list.isEmpty());
        });
        Feedback.load(staff, client::purchaseOrders).ifPresent(orders::setItems);
    }
}
