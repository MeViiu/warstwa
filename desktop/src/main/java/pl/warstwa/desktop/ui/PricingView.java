package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Pricing;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Labels;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Cennik druku z pliku: z tych stawek serwer liczy każdą wycenę w sklepie. */
@Route(value = "cennik", layout = MainLayout.class)
@PageTitle("Cennik druku – Warstwa")
@RequiresSection(Section.PRICING)
public class PricingView extends VerticalLayout {

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final Map<String, BigDecimalField> perKg = new LinkedHashMap<>();
    private final Map<String, BigDecimalField> shipping = new LinkedHashMap<>();
    private final BigDecimalField energy = Forms.decimal("Prąd", null, "zł/kWh");
    private final IntegerField power = Forms.integer("Moc drukarki", null, 1, 5000);
    private final BigDecimalField machine = Forms.decimal("Amortyzacja drukarki", null, "zł/h");
    private final BigDecimalField labour = Forms.decimal("Stawka pracy", null, "zł/h");
    private final IntegerField labourMinutes = Forms.integer("Praca na zlecenie", null, 0, 600);
    private final BigDecimalField margin = Forms.decimal("Marża", null, "%");
    private final BigDecimalField minimum = Forms.decimal("Minimalna wartość zlecenia", null, "zł");
    private final BigDecimalField gramsPerHour = Forms.decimal("Wydajność drukarki", null, "g/h");
    private final BigDecimalField waste = Forms.decimal("Naddatek materiału", null, "%");
    private final IntegerField buildX = Forms.integer("Stół X", null, 50, 1000);
    private final IntegerField buildY = Forms.integer("Stół Y", null, 50, 1000);
    private final IntegerField buildZ = Forms.integer("Stół Z", null, 50, 1000);
    private final IntegerField printers = Forms.integer("Liczba drukarek (do terminu realizacji)", null, 1, 100);
    private final BigDecimalField freeShipping = Forms.decimal("Darmowa dostawa od", null, "zł");
    private Pricing loaded;

    public PricingView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        power.setSuffixComponent(new com.vaadin.flow.component.html.Span("W"));
        labourMinutes.setSuffixComponent(new com.vaadin.flow.component.html.Span("min"));
        FormLayout materials = new FormLayout();
        for (String material : Labels.FILAMENTS) {
            BigDecimalField field = Forms.decimal(material, null, "zł/kg");
            perKg.put(material, field);
            materials.add(field);
        }
        FormLayout costs = new FormLayout(energy, power, machine, labour, labourMinutes, margin, minimum, gramsPerHour,
                waste, buildX, buildY, buildZ, printers);
        FormLayout delivery = new FormLayout();
        for (String method : Labels.SHIPPING) {
            BigDecimalField field = Forms.decimal(Labels.of(method), null, "zł");
            shipping.put(method, field);
            delivery.add(field);
        }
        delivery.add(freeShipping);
        Button save = new Button("Zapisz cennik", click -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(new H2("Cennik druku z pliku"),
                new Paragraph("Puste pole przy materiale znaczy, że sklep go nie oferuje. Zmiany działają od razu dla nowych wycen."),
                new H3("Filamenty"), materials, new H3("Koszty i drukarki"), costs, new H3("Dostawa"), delivery, save);
        Feedback.load(staff, client::pricing).ifPresent(this::show);
    }

    private void show(Pricing pricing) {
        loaded = pricing;
        perKg.forEach((material, field) -> field.setValue(pricing.pricePerKg() == null ? null
                : pricing.pricePerKg().get(material)));
        shipping.forEach((method, field) -> field.setValue(pricing.shippingPrices() == null ? null
                : pricing.shippingPrices().get(method)));
        energy.setValue(pricing.energyPricePerKwh());
        power.setValue(pricing.printerPowerWatts());
        machine.setValue(pricing.machineRatePerHour());
        labour.setValue(pricing.labourRatePerHour());
        labourMinutes.setValue(pricing.labourMinutesPerOrder());
        margin.setValue(pricing.marginPercent());
        minimum.setValue(pricing.minimumPrice());
        gramsPerHour.setValue(pricing.gramsPerHour());
        waste.setValue(pricing.wastePercent());
        buildX.setValue(pricing.buildX());
        buildY.setValue(pricing.buildY());
        buildZ.setValue(pricing.buildZ());
        printers.setValue(pricing.printerCount());
        freeShipping.setValue(pricing.freeShippingFrom());
    }

    private void save() {
        if (loaded == null) {
            return;
        }
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        perKg.forEach((material, field) -> {
            if (field.getValue() != null) {
                prices.put(material, field.getValue());
            }
        });
        Map<String, BigDecimal> deliveries = new LinkedHashMap<>();
        shipping.forEach((method, field) -> deliveries.put(method, field.getValue() == null ? BigDecimal.ZERO
                : field.getValue()));
        if (prices.isEmpty()) {
            Feedback.error("Podaj cenę co najmniej jednego filamentu.");
            return;
        }
        Pricing changed = new Pricing(prices, energy.getValue(), value(power, loaded.printerPowerWatts()),
                machine.getValue(), labour.getValue(), value(labourMinutes, loaded.labourMinutesPerOrder()),
                margin.getValue(), minimum.getValue(), gramsPerHour.getValue(), waste.getValue(),
                value(buildX, loaded.buildX()), value(buildY, loaded.buildY()), value(buildZ, loaded.buildZ()),
                deliveries, freeShipping.getValue(), value(printers, loaded.printerCount()));
        Feedback.load(staff, () -> client.savePricing(changed)).ifPresent(saved -> {
            show(saved);
            Feedback.success("Cennik zapisany. Nowe wyceny w sklepie liczą się według niego.");
        });
    }

    private static int value(IntegerField field, int fallback) {
        return field.getValue() == null ? fallback : field.getValue();
    }
}
