package pl.warstwa.desktop.ui.inventory;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.ui.Forms;
import pl.warstwa.desktop.ui.format.Labels;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Formularz produktu sklepu, te same pola co w aplikacji na telefonie: dane podstawowe, pola sklepu
 * (kategoria, opisy PL/EN, czas wykonania) i napis klienta. Stan zmienia się przyjęciem na stan,
 * więc przy edycji pole stanu jest tylko do odczytu.
 */
public class ProductForm extends FormLayout {

    static final int MAX_PERSONAL_TEXT = 40;
    static final int MAX_LEAD_TIME = 60;
    private static final String NO_MATERIAL = "";

    private final TextField sku = Forms.text("SKU", 40, null);
    private final TextField name = Forms.text("Nazwa", 120, null);
    private final TextField nameEn = Forms.text("Nazwa angielska", 120, null);
    private final BigDecimalField price = Forms.decimal("Cena", null, "zł");
    private final BigDecimalField quantity = Forms.decimal("Stan", BigDecimal.ZERO, "szt.");
    private final BigDecimalField minQuantity = Forms.decimal("Próg (alert poniżej)", BigDecimal.ZERO, "szt.");
    private final TextField location = Forms.text("Miejsce w magazynie", 60, null);
    private final Select<String> category = new Select<>();
    private final Select<String> material = new Select<>();
    private final TextField color = Forms.text("Kolor", 40, null);
    private final IntegerField leadTime = Forms.integer("Czas wykonania (dni)", 3, 1, MAX_LEAD_TIME);
    private final Checkbox featured = new Checkbox("Polecany na stronie głównej");
    private final TextArea description = new TextArea("Opis");
    private final TextArea descriptionEn = new TextArea("Opis angielski");
    private final Checkbox personalized = new Checkbox("Klient może dodać napis");
    private final TextField personalLabel = Forms.text("Pytanie do klienta", 60, null);
    private final TextField personalLabelEn = Forms.text("Pytanie po angielsku", 60, null);
    private final IntegerField personalLength = Forms.integer("Najdłuższy napis (znaki)", 12, 1, MAX_PERSONAL_TEXT);
    private final BigDecimalField surcharge = Forms.decimal("Dopłata za napis", null, "zł");
    private final Checkbox personalRequired = new Checkbox("Napis wymagany");

    public ProductForm(Product product) {
        category.setLabel("Kategoria");
        category.setItems(Labels.CATEGORIES);
        category.setItemLabelGenerator(Labels::of);
        category.setValue(Labels.CATEGORIES.get(0));
        List<String> materials = new ArrayList<>(List.of(NO_MATERIAL));
        materials.addAll(Labels.FILAMENTS);
        material.setLabel("Materiał");
        material.setItems(materials);
        material.setItemLabelGenerator(value -> value.isEmpty() ? "–" : value);
        material.setValue(NO_MATERIAL);
        description.setMaxLength(2000);
        descriptionEn.setMaxLength(2000);
        personalLabel.setPlaceholder("np. Imię na breloku");
        personalized.addValueChangeListener(event -> showPersonalization(event.getValue()));
        sku.setRequired(true);
        name.setRequired(true);
        price.setRequiredIndicatorVisible(true);

        add(sku, name, nameEn, price, quantity, minQuantity, location, category, material, color, leadTime, featured);
        add(description, 2);
        add(descriptionEn, 2);
        H4 personalHeader = new H4("Napis klienta");
        add(personalHeader, 2);
        add(personalized, 2);
        add(personalLabel, personalLabelEn, personalLength, surcharge, personalRequired);
        setResponsiveSteps(new ResponsiveStep("0", 1), new ResponsiveStep("32rem", 2));
        fill(product);
    }

    private void fill(Product product) {
        if (product == null) {
            showPersonalization(false);
            return;
        }
        sku.setValue(product.sku());
        name.setValue(product.name());
        nameEn.setValue(text(product.nameEn()));
        price.setValue(product.price());
        quantity.setValue(product.quantity());
        quantity.setReadOnly(true);
        quantity.setHelperText("Zmieniasz przyjęciem na stan");
        minQuantity.setValue(product.minQuantity());
        location.setValue(text(product.location()));
        if (Labels.isOneOf(Labels.CATEGORIES, product.category())) {
            category.setValue(product.category());
        }
        material.setValue(Labels.isOneOf(Labels.FILAMENTS, product.material()) ? product.material() : NO_MATERIAL);
        color.setValue(text(product.color()));
        leadTime.setValue(product.leadTimeDays() == null ? 3 : product.leadTimeDays());
        featured.setValue(product.featured());
        description.setValue(text(product.description()));
        descriptionEn.setValue(text(product.descriptionEn()));
        personalized.setValue(product.personalized());
        personalLabel.setValue(text(product.personalizationLabel()));
        personalLabelEn.setValue(text(product.personalizationLabelEn()));
        if (product.personalized()) {
            personalLength.setValue(product.personalizationMaxLength());
        }
        surcharge.setValue(product.personalizationSurcharge() == null
                || product.personalizationSurcharge().signum() == 0 ? null : product.personalizationSurcharge());
        personalRequired.setValue(product.personalizationRequired());
        showPersonalization(product.personalized());
    }

    private void showPersonalization(boolean visible) {
        personalLabel.setVisible(visible);
        personalLabelEn.setVisible(visible);
        personalLength.setVisible(visible);
        surcharge.setVisible(visible);
        personalRequired.setVisible(visible);
    }

    /** Pierwszy problem do pokazania pracownikowi albo pusty, gdy formularz jest poprawny. */
    public Optional<String> problem() {
        if (sku.getValue().isBlank() || name.getValue().isBlank()) {
            return Optional.of("Podaj SKU i nazwę produktu.");
        }
        if (price.getValue() == null || price.getValue().signum() <= 0) {
            return Optional.of("Cena musi być większa od zera.");
        }
        if (quantity.getValue() == null || quantity.getValue().signum() < 0
                || minQuantity.getValue() == null || minQuantity.getValue().signum() < 0) {
            return Optional.of("Stan i próg nie mogą być ujemne.");
        }
        if (leadTime.getValue() == null || leadTime.getValue() < 1 || leadTime.getValue() > MAX_LEAD_TIME) {
            return Optional.of("Czas wykonania: od 1 do " + MAX_LEAD_TIME + " dni.");
        }
        if (personalized.getValue()) {
            if (personalLabel.getValue().isBlank()) {
                return Optional.of("Wpisz pytanie do klienta, np. „Imię na breloku”.");
            }
            Integer length = personalLength.getValue();
            if (length == null || length < 1 || length > MAX_PERSONAL_TEXT) {
                return Optional.of("Napis może mieć od 1 do " + MAX_PERSONAL_TEXT + " znaków.");
            }
            if (surcharge.getValue() != null && (surcharge.getValue().signum() < 0
                    || surcharge.getValue().compareTo(new BigDecimal("1000")) > 0)) {
                return Optional.of("Dopłata za napis: od 0 do 1000 zł.");
            }
        }
        return Optional.empty();
    }

    public ProductRequest toRequest() {
        boolean personal = personalized.getValue();
        return new ProductRequest(sku.getValue().trim(), name.getValue().trim(), Forms.blankToNull(nameEn.getValue()),
                price.getValue(), quantity.getValue(), minQuantity.getValue(), Forms.blankToNull(location.getValue()),
                category.getValue(), Forms.blankToNull(description.getValue()),
                Forms.blankToNull(descriptionEn.getValue()),
                material.getValue().isEmpty() ? null : material.getValue(), Forms.blankToNull(color.getValue()),
                featured.getValue(), leadTime.getValue(),
                personal ? Forms.blankToNull(personalLabel.getValue()) : null,
                personal ? Forms.blankToNull(personalLabelEn.getValue()) : null,
                personal ? personalLength.getValue() : 0,
                personal && personalRequired.getValue(),
                personal && surcharge.getValue() != null ? surcharge.getValue() : BigDecimal.ZERO);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
