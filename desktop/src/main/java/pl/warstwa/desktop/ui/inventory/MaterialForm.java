package pl.warstwa.desktop.ui.inventory;

import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import pl.warstwa.desktop.api.dto.ManagementDtos.MaterialRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.ui.Forms;
import pl.warstwa.desktop.ui.format.Labels;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Formularz materiału produkcyjnego: filament (rodzaj i kolor) albo akcesorium (kategoria).
 * Cenę zakupu widzi i zmienia tylko kierownictwo.
 */
public class MaterialForm extends FormLayout {

    static final Pattern COLOR = Pattern.compile("#[0-9A-Fa-f]{6}");

    private final Select<String> kind = new Select<>();
    private final TextField name = Forms.text("Nazwa", 120, null);
    private final Select<String> filament = new Select<>();
    private final TextField colorHex = Forms.text("Kolor (#RRGGBB)", 7, "#000000");
    private final TextField category = Forms.text("Kategoria akcesorium", 60, null);
    private final BigDecimalField quantity = Forms.decimal("Stan", BigDecimal.ZERO, null);
    private final BigDecimalField minQuantity = Forms.decimal("Próg (alert poniżej)", BigDecimal.ZERO, null);
    private final TextField location = Forms.text("Miejsce w magazynie", 60, null);
    private final BigDecimalField purchasePrice = Forms.decimal("Cena zakupu za jednostkę", null, "zł");
    private final boolean showPrices;

    public MaterialForm(Material material, boolean showPrices) {
        this.showPrices = showPrices;
        kind.setLabel("Rodzaj");
        kind.setItems(List.of("FILAMENT", "ACCESSORY"));
        kind.setItemLabelGenerator(Labels::of);
        kind.setValue("FILAMENT");
        kind.addValueChangeListener(event -> showKind(event.getValue()));
        filament.setLabel("Materiał filamentu");
        filament.setItems(Labels.FILAMENTS);
        filament.setValue("PLA");
        quantity.setHelperText("filament w gramach, akcesoria w sztukach");
        purchasePrice.setVisible(showPrices);
        add(kind, name, filament, colorHex, category, quantity, minQuantity, location, purchasePrice);
        setResponsiveSteps(new ResponsiveStep("0", 1), new ResponsiveStep("32rem", 2));
        fill(material);
    }

    private void fill(Material material) {
        if (material == null) {
            showKind("FILAMENT");
            return;
        }
        kind.setValue(material.filament() ? "FILAMENT" : "ACCESSORY");
        kind.setReadOnly(true);
        name.setValue(material.name());
        if (Labels.isOneOf(Labels.FILAMENTS, material.material())) {
            filament.setValue(material.material());
        }
        colorHex.setValue(material.colorHex() == null ? "#000000" : material.colorHex());
        category.setValue(material.category() == null ? "" : material.category());
        quantity.setValue(material.quantity());
        quantity.setReadOnly(true);
        quantity.setHelperText("Zmieniasz przyjęciem na stan");
        minQuantity.setValue(material.minQuantity());
        location.setValue(material.location() == null ? "" : material.location());
        purchasePrice.setValue(material.purchasePricePerUnit());
        showKind(kind.getValue());
    }

    private void showKind(String value) {
        boolean isFilament = "FILAMENT".equals(value);
        filament.setVisible(isFilament);
        colorHex.setVisible(isFilament);
        category.setVisible(!isFilament);
    }

    public Optional<String> problem() {
        if (name.getValue().isBlank()) {
            return Optional.of("Podaj nazwę materiału.");
        }
        if ("FILAMENT".equals(kind.getValue()) && !COLOR.matcher(colorHex.getValue().trim()).matches()) {
            return Optional.of("Kolor wpisz w formacie #RRGGBB, np. #FF6600.");
        }
        if (quantity.getValue() == null || quantity.getValue().signum() < 0
                || minQuantity.getValue() == null || minQuantity.getValue().signum() < 0) {
            return Optional.of("Stan i próg nie mogą być ujemne.");
        }
        if (purchasePrice.getValue() != null && purchasePrice.getValue().signum() < 0) {
            return Optional.of("Cena zakupu nie może być ujemna.");
        }
        return Optional.empty();
    }

    public MaterialRequest toRequest() {
        boolean isFilament = "FILAMENT".equals(kind.getValue());
        return new MaterialRequest(kind.getValue(), name.getValue().trim(),
                isFilament ? filament.getValue() : null,
                isFilament ? colorHex.getValue().trim().toUpperCase(java.util.Locale.ROOT) : null,
                isFilament ? null : Forms.blankToNull(category.getValue()),
                quantity.getValue(), minQuantity.getValue(), Forms.blankToNull(location.getValue()),
                showPrices ? purchasePrice.getValue() : null);
    }
}
