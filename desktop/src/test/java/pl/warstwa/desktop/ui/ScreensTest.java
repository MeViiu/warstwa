package pl.warstwa.desktop.ui;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Employee;
import pl.warstwa.desktop.api.dto.ManagementDtos.MaterialRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.platform.BrowserShell;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Role;
import pl.warstwa.desktop.session.StaffSession;
import pl.warstwa.desktop.ui.inventory.MaterialForm;
import pl.warstwa.desktop.ui.inventory.ProductForm;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Nowe ekrany: kto widzi przyciski zmian, formularze magazynu i kosz. */
class ScreensTest extends BrowserlessTest {

    private static final Instant LATER = Instant.parse("2099-01-01T00:00:00Z");

    private final WarstwaClient client = mock(WarstwaClient.class);
    private final ManagementClient management = mock(ManagementClient.class);
    private final CurrentStaff staff = mock(CurrentStaff.class);



    private void signedInAs(Role role) {
        when(staff.get()).thenReturn(Optional.of(new StaffSession("t", LATER, "x", "X", role)));
    }

    static Product product(boolean personalized) {
        return new Product(5, "BRL-IMIE", "Brelok z imieniem", "Name keyring", new BigDecimal("12.00"),
                new BigDecimal("40"), new BigDecimal("10"), false, "IN_STOCK", "A1", "KEYRINGS", "Opis", null, "PLA",
                "czarny", true, 3, personalized ? "Imię" : null, null, personalized ? 12 : 0, personalized,
                BigDecimal.ZERO, List.of(1L, 2L), null);
    }

    @Test
    void warehouseEditsInventoryButSalesOnlyLooks() {
        when(client.products()).thenReturn(List.of(product(true)));
        when(client.materials()).thenReturn(List.of());
        signedInAs(Role.WAREHOUSE);
        InventoryView warehouse = new InventoryView(client, management, staff, new BrowserShell());
        UI.getCurrent().add(warehouse);
        assertThat(find(Button.class, warehouse).withText("Nowy produkt").all()).hasSize(1);
        UI.getCurrent().remove(warehouse);

        signedInAs(Role.SALES);
        InventoryView sales = new InventoryView(client, management, staff, new BrowserShell());
        UI.getCurrent().add(sales);
        assertThat(find(Button.class, sales).withText("Nowy produkt").all()).isEmpty();
        // Sprzedawca nie widzi magazynu produkcyjnego, więc aplikacja nawet nie pyta o materiały.
        verify(client).materials();
    }

    @Test
    void productFormKeepsPersonalizationAndStockRules() {
        ProductForm form = new ProductForm(product(true));
        UI.getCurrent().add(form);

        assertThat(find(BigDecimalField.class, form).withLabel("Stan").single().isReadOnly()).isTrue();
        assertThat(form.problem()).isEmpty();
        ProductRequest request = form.toRequest();
        assertThat(request.sku()).isEqualTo("BRL-IMIE");
        assertThat(request.personalizationMaxLength()).isEqualTo(12);
        assertThat(request.personalizationRequired()).isTrue();
        assertThat(request.nameEn()).isEqualTo("Name keyring");
        assertThat(request.descriptionEn()).isNull();

        find(BigDecimalField.class, form).withLabel("Cena").single().setValue(BigDecimal.ZERO);
        assertThat(form.problem()).contains("Cena musi być większa od zera.");

        ProductForm plain = new ProductForm(product(false));
        UI.getCurrent().add(plain);
        assertThat(plain.toRequest().personalizationLabel()).isNull();
        assertThat(plain.toRequest().personalizationMaxLength()).isZero();

        ProductForm empty = new ProductForm(null);
        UI.getCurrent().add(empty);
        assertThat(empty.problem()).contains("Podaj SKU i nazwę produktu.");
        find(TextField.class, empty).withLabel("SKU").single().setValue("NOWY-1");
        find(TextField.class, empty).withLabel("Nazwa").single().setValue("Nowy");
        find(BigDecimalField.class, empty).withLabel("Cena").single().setValue(new BigDecimal("9.99"));
        assertThat(empty.problem()).isEmpty();
        assertThat(empty.toRequest().category()).isEqualTo("KEYRINGS");
        assertThat(empty.toRequest().material()).isNull();
    }

    @Test
    void materialFormChecksColourAndHidesPricesFromWarehouse() {
        MaterialForm form = new MaterialForm(null, false);
        UI.getCurrent().add(form);
        find(TextField.class, form).withLabel("Nazwa").single().setValue("PLA pomarańczowy");
        find(TextField.class, form).withLabel("Kolor (#RRGGBB)").single().setValue("pomarańczowy");
        assertThat(form.problem()).get().asString().contains("#RRGGBB");
        find(TextField.class, form).withLabel("Kolor (#RRGGBB)").single().setValue("#ff6600");
        assertThat(form.problem()).isEmpty();
        MaterialRequest request = form.toRequest();
        assertThat(request.kind()).isEqualTo("FILAMENT");
        assertThat(request.colorHex()).isEqualTo("#FF6600");
        assertThat(request.purchasePricePerUnit()).isNull();

        Material accessory = new Material(3, "ACCESSORY", "Kółko 25 mm", new BigDecimal("35"), new BigDecimal("50"),
                "szt.", true, null, null, null, null, "kółka", new BigDecimal("0.20"), null);
        MaterialForm edit = new MaterialForm(accessory, true);
        UI.getCurrent().add(edit);
        assertThat(edit.toRequest().kind()).isEqualTo("ACCESSORY");
        assertThat(edit.toRequest().category()).isEqualTo("kółka");
        assertThat(edit.toRequest().purchasePricePerUnit()).isEqualByComparingTo("0.20");
        assertThat(edit.toRequest().colorHex()).isNull();
    }

    @Test
    void onlyOwnerDeletesForeverFromTrash() {
        when(management.productsTrash()).thenReturn(List.of(product(false)));
        when(management.materialsTrash()).thenReturn(List.of());
        when(management.discountsTrash()).thenReturn(List.of());
        signedInAs(Role.MANAGER);
        TrashView manager = new TrashView(management, staff);
        UI.getCurrent().add(manager);
        TrashView.Entry entry = new TrashView.Entry("products", 5, "Produkt", "Brelok", null);
        com.vaadin.flow.component.Component managerActions = manager.actions(entry);
        UI.getCurrent().add(managerActions);
        assertThat(find(Button.class, managerActions).withText("Usuń na zawsze").all()).isEmpty();
        test(find(Button.class, managerActions).withText("Przywróć").single()).click();
        verify(management).restore("products", 5);
        UI.getCurrent().remove(manager);

        signedInAs(Role.OWNER);
        TrashView owner = new TrashView(management, staff);
        UI.getCurrent().add(owner);
        com.vaadin.flow.component.Component ownerActions = owner.actions(entry);
        UI.getCurrent().add(ownerActions);
        assertThat(find(Button.class, ownerActions).withText("Usuń na zawsze").all()).hasSize(1);
        verify(management, never()).deleteForever("products", 5);
    }

    @Test
    void managerSeesEmployeesButOnlyOwnerChangesThem() {
        when(management.employees()).thenReturn(List.of(new Employee(1, "anna", "Anna", "SALES", true)));
        signedInAs(Role.MANAGER);
        EmployeesView manager = new EmployeesView(management, staff);
        UI.getCurrent().add(manager);
        assertThat(find(Button.class, manager).withText("Nowe konto").all()).isEmpty();
        UI.getCurrent().remove(manager);

        signedInAs(Role.OWNER);
        EmployeesView owner = new EmployeesView(management, staff);
        UI.getCurrent().add(owner);
        assertThat(find(Button.class, owner).withText("Nowe konto").all()).hasSize(1);
    }
}
