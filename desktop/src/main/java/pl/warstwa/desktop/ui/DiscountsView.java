package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Discount;
import pl.warstwa.desktop.api.dto.ManagementDtos.DiscountRequest;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.Labels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

/**
 * Kody rabatowe: procentowe albo kwotowe, dla sklepu, druku z pliku albo obu, z progiem zamówienia,
 * limitem użyć i datami ważności. Licznik użyć, wyłączanie i przenoszenie do kosza.
 */
@Route(value = "rabaty", layout = MainLayout.class)
@PageTitle("Kody rabatowe – Warstwa")
@RequiresSection(Section.DISCOUNTS)
public class DiscountsView extends VerticalLayout {

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final Grid<Discount> grid = new Grid<>();

    public DiscountsView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        setSizeFull();
        grid.addColumn(Discount::code).setHeader("Kod").setAutoWidth(true);
        grid.addColumn(DiscountsView::valueLabel).setHeader("Rabat").setAutoWidth(true);
        grid.addColumn(DiscountsView::conditions).setHeader("Warunki").setFlexGrow(1);
        grid.addColumn(d -> d.usedCount() + (d.maxUses() == null ? "" : " z " + d.maxUses())).setHeader("Użycia")
                .setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(d -> Ui.badge(d.active() ? "aktywny" : "wyłączony", d.active() ? "success" : "contrast"))
                .setHeader("Stan").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(d -> {
            Button edit = new Button("Edytuj", click -> edit(d));
            edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
            Button trash = new Button(VaadinIcon.TRASH.create(), click -> Forms.confirm("Przenieść do kosza?",
                    "Kod " + d.code() + " przestanie działać w sklepie.", "Do kosza", true, () -> {
                        if (Feedback.run(staff, () -> client.trash("discount-codes", d.id()))) {
                            Feedback.success("Kod " + d.code() + " jest w koszu.");
                            reload();
                        }
                    }));
            trash.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            trash.setAriaLabel("Do kosza");
            return new HorizontalLayout(edit, trash);
        }).setAutoWidth(true).setFlexGrow(0);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        Button add = new Button("Nowy kod", VaadinIcon.PLUS.create(), click -> edit(null));
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout head = new HorizontalLayout(new H2("Kody rabatowe"), add);
        head.setAlignItems(Alignment.BASELINE);
        add(head, grid);
        reload();
    }

    static String valueLabel(Discount d) {
        return "PERCENT".equals(d.type()) ? Formats.number(d.value()) + "%" : Formats.money(d.value());
    }

    static String conditions(Discount d) {
        StringBuilder text = new StringBuilder(Labels.of(d.scope()));
        if (d.minOrderValue() != null && d.minOrderValue().signum() > 0) {
            text.append(" · od ").append(Formats.money(d.minOrderValue()));
        }
        if (d.validFrom() != null) {
            text.append(" · od ").append(d.validFrom());
        }
        if (d.validUntil() != null) {
            text.append(" · do ").append(d.validUntil());
        }
        return text.toString();
    }

    void edit(Discount discount) {
        TextField code = Forms.text("Kod", 30, discount == null ? null : discount.code());
        code.setHelperText("Wielkie litery i cyfry, np. WIOSNA10");
        TextField description = Forms.text("Opis (dla pracowni)", 120, discount == null ? null : discount.description());
        Select<String> type = new Select<>();
        type.setLabel("Rodzaj");
        type.setItems(Labels.DISCOUNT_TYPES);
        type.setItemLabelGenerator(Labels::of);
        type.setValue(discount == null ? "PERCENT" : discount.type());
        BigDecimalField value = Forms.decimal("Wartość (% albo zł)", discount == null ? null : discount.value(), null);
        Select<String> scope = new Select<>();
        scope.setLabel("Gdzie działa");
        scope.setItems(Labels.DISCOUNT_SCOPES);
        scope.setItemLabelGenerator(Labels::of);
        scope.setValue(discount == null || discount.scope() == null ? "ALL" : discount.scope());
        BigDecimalField minOrder = Forms.decimal("Minimalna wartość zamówienia",
                discount == null ? null : discount.minOrderValue(), "zł");
        IntegerField maxUses = Forms.integer("Limit użyć (puste = bez limitu)",
                discount == null ? null : discount.maxUses(), 1, 100_000);
        DatePicker from = new DatePicker("Ważny od", discount == null ? null : discount.validFrom());
        DatePicker until = new DatePicker("Ważny do", discount == null ? null : discount.validUntil());
        Checkbox active = new Checkbox("Aktywny", discount == null || discount.active());
        FormLayout form = new FormLayout(code, description, type, value, scope, minOrder, maxUses, from, until, active);
        Forms.dialog(discount == null ? "Nowy kod rabatowy" : "Kod " + discount.code(), form, "Zapisz", () -> {
            Optional<String> problem = problem(code.getValue(), type.getValue(), value.getValue(), from.getValue(),
                    until.getValue());
            if (problem.isPresent()) {
                Feedback.error(problem.get());
                return false;
            }
            DiscountRequest request = new DiscountRequest(code.getValue().trim().toUpperCase(Locale.ROOT),
                    Forms.blankToNull(description.getValue()), type.getValue(), value.getValue(), scope.getValue(),
                    minOrder.getValue(), maxUses.getValue(), from.getValue(), until.getValue(), active.getValue());
            return Feedback.load(staff, () -> client.saveDiscount(discount == null ? null : discount.id(), request))
                    .map(saved -> {
                        Feedback.success("Zapisano kod " + saved.code());
                        reload();
                        return true;
                    }).orElse(false);
        });
    }

    static Optional<String> problem(String code, String type, BigDecimal value, LocalDate from, LocalDate until) {
        if (code == null || code.isBlank()) {
            return Optional.of("Podaj kod.");
        }
        if (value == null || value.signum() <= 0) {
            return Optional.of("Wartość rabatu musi być większa od zera.");
        }
        if ("PERCENT".equals(type) && value.compareTo(BigDecimal.valueOf(100)) > 0) {
            return Optional.of("Rabat procentowy może wynosić najwyżej 100%.");
        }
        if (from != null && until != null && until.isBefore(from)) {
            return Optional.of("Data „do” nie może być wcześniejsza niż „od”.");
        }
        return Optional.empty();
    }

    private void reload() {
        Feedback.load(staff, client::discounts).ifPresent(grid::setItems);
    }
}
