package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.AmountRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.session.StaffSession;
import pl.warstwa.desktop.ui.format.Formats;
import pl.warstwa.desktop.ui.format.Labels;
import pl.warstwa.desktop.ui.inventory.MaterialForm;
import pl.warstwa.desktop.ui.inventory.PhotosDialog;
import pl.warstwa.desktop.ui.inventory.ProductForm;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Magazyn sprzedażowy (produkty sklepu) i produkcyjny (filamenty, akcesoria): wyszukiwanie, braki,
 * a dla właściciela, kierownika i magazyniera także dodawanie, edycja, przyjęcia na stan, zdjęcia i kosz.
 */
@Route(value = "magazyn", layout = MainLayout.class)
@PageTitle("Magazyn – Warstwa")
@RequiresSection(Section.INVENTORY)
public class InventoryView extends VerticalLayout {

    private final WarstwaClient client;
    private final ManagementClient management;
    private final CurrentStaff staff;
    private final DesktopShell shell;
    private final boolean canEdit;
    private final boolean canSeeMaterials;
    private final boolean canSeePrices;
    private final Grid<Product> products = new Grid<>();
    private final Grid<Material> materials = new Grid<>();
    private final TextField search = new TextField();
    private List<Product> allProducts = List.of();
    private List<Material> allMaterials = List.of();

    public InventoryView(WarstwaClient client, ManagementClient management, CurrentStaff staff, DesktopShell shell) {
        this.shell = shell;
        this.client = client;
        this.management = management;
        this.staff = staff;
        StaffSession current = staff.get().orElse(null);
        canEdit = current != null && current.may(Permission.EDIT_INVENTORY);
        canSeeMaterials = current != null && current.may(Permission.SEE_MATERIALS);
        canSeePrices = current != null && current.may(Permission.SEE_PURCHASE_PRICES);
        setSizeFull();
        search.setPlaceholder("Szukaj po nazwie, SKU albo miejscu");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setWidth("22rem");
        search.addValueChangeListener(event -> applyFilter());

        buildProductGrid();
        buildMaterialGrid();
        TabSheet tabs = new TabSheet();
        tabs.add("Produkty", products);
        if (canSeeMaterials) {
            tabs.add("Materiały", materials);
        }
        tabs.setSizeFull();
        HorizontalLayout head = new HorizontalLayout(new H2("Magazyn"), search);
        head.setAlignItems(Alignment.BASELINE);
        if (canEdit) {
            Button newProduct = new Button("Nowy produkt", VaadinIcon.PLUS.create(), click -> editProduct(null));
            newProduct.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            head.add(newProduct);
            if (canSeeMaterials) {
                head.add(new Button("Nowy materiał", VaadinIcon.PLUS.create(), click -> editMaterial(null)));
            }
        }
        add(head, tabs);
        reload();
    }

    private void buildProductGrid() {
        products.addColumn(Product::sku).setHeader("SKU").setAutoWidth(true).setFlexGrow(0).setSortable(true);
        products.addColumn(p -> p.name() + (p.personalized() ? " (z napisem)" : "")).setHeader("Nazwa").setFlexGrow(1)
                .setSortable(true);
        products.addColumn(p -> Labels.of(p.category())).setHeader("Kategoria").setAutoWidth(true).setFlexGrow(0);
        products.addColumn(p -> Formats.money(p.price())).setHeader("Cena").setAutoWidth(true).setFlexGrow(0);
        products.addColumn(p -> Formats.number(p.quantity())).setHeader("Stan").setAutoWidth(true).setFlexGrow(0);
        products.addColumn(p -> Formats.number(p.minQuantity())).setHeader("Próg").setAutoWidth(true).setFlexGrow(0);
        products.addColumn(p -> Formats.text(p.location())).setHeader("Miejsce").setAutoWidth(true).setFlexGrow(0);
        products.addColumn(p -> p.safeImageIds().size()).setHeader("Zdjęcia").setAutoWidth(true).setFlexGrow(0);
        if (canEdit) {
            products.addComponentColumn(this::productActions).setHeader("").setAutoWidth(true).setFlexGrow(0);
        }
        products.setPartNameGenerator(p -> p.low() ? "low" : null);
        products.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
    }

    private void buildMaterialGrid() {
        materials.addColumn(Material::name).setHeader("Nazwa").setFlexGrow(1).setSortable(true);
        materials.addColumn(m -> m.filament() ? "Filament " + Formats.text(m.material()) : "Akcesorium"
                + (m.category() == null ? "" : " · " + m.category())).setHeader("Rodzaj").setAutoWidth(true);
        materials.addColumn(m -> Formats.number(m.quantity()) + " " + Formats.text(m.unit())).setHeader("Stan")
                .setAutoWidth(true).setFlexGrow(0);
        materials.addColumn(m -> Formats.number(m.minQuantity()) + " " + Formats.text(m.unit())).setHeader("Próg")
                .setAutoWidth(true).setFlexGrow(0);
        materials.addColumn(m -> Formats.text(m.location())).setHeader("Miejsce").setAutoWidth(true).setFlexGrow(0);
        if (canSeePrices) {
            materials.addColumn(m -> Formats.money(m.purchasePricePerUnit())).setHeader("Cena zakupu / jedn.")
                    .setAutoWidth(true).setFlexGrow(0);
        }
        if (canEdit) {
            materials.addComponentColumn(this::materialActions).setHeader("").setAutoWidth(true).setFlexGrow(0);
        }
        materials.setPartNameGenerator(m -> m.low() ? "low" : null);
        materials.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
    }

    private Component productActions(Product product) {
        return actions(
                icon(VaadinIcon.EDIT, "Edytuj", () -> editProduct(product)),
                icon(VaadinIcon.PLUS_CIRCLE, "Przyjęcie na stan", () -> restock(product.name(), "szt.",
                        amount -> management.restockProduct(product.id(), amount))),
                icon(VaadinIcon.PICTURE, "Zdjęcia do sklepu", () -> photos(product)),
                icon(VaadinIcon.TRASH, "Do kosza", () -> trash("products", product.id(), product.name())));
    }

    private Component materialActions(Material material) {
        return actions(
                icon(VaadinIcon.EDIT, "Edytuj", () -> editMaterial(material)),
                icon(VaadinIcon.PLUS_CIRCLE, "Przyjęcie na stan", () -> restock(material.name(),
                        Formats.text(material.unit()), amount -> management.restockMaterial(material.id(), amount))),
                icon(VaadinIcon.TRASH, "Do kosza", () -> trash("materials", material.id(), material.name())));
    }

    private static HorizontalLayout actions(Button... buttons) {
        HorizontalLayout row = new HorizontalLayout(buttons);
        row.setSpacing(false);
        return row;
    }

    private static Button icon(VaadinIcon icon, String label, Runnable action) {
        Button button = new Button(icon.create(), click -> action.run());
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON);
        button.setAriaLabel(label);
        button.setTooltipText(label);
        return button;
    }

    void editProduct(Product product) {
        ProductForm form = new ProductForm(product);
        Forms.dialog(product == null ? "Nowy produkt" : "Edycja: " + product.name(), form, "Zapisz", () -> {
            if (form.problem().isPresent()) {
                Feedback.error(form.problem().get());
                return false;
            }
            return Feedback.load(staff, () -> management.saveProduct(product == null ? null : product.id(),
                    form.toRequest())).map(saved -> {
                        Feedback.success("Zapisano: " + saved.name());
                        reload();
                        return true;
                    }).orElse(false);
        });
    }

    void editMaterial(Material material) {
        MaterialForm form = new MaterialForm(material, canSeePrices);
        Forms.dialog(material == null ? "Nowy materiał" : "Edycja: " + material.name(), form, "Zapisz", () -> {
            if (form.problem().isPresent()) {
                Feedback.error(form.problem().get());
                return false;
            }
            return Feedback.load(staff, () -> management.saveMaterial(material == null ? null : material.id(),
                    form.toRequest())).map(saved -> {
                        Feedback.success("Zapisano: " + saved.name());
                        reload();
                        return true;
                    }).orElse(false);
        });
    }

    private void restock(String name, String unit, Consumer<AmountRequest> save) {
        BigDecimalField amount = Forms.decimal("Ile przyjąć", null, unit);
        amount.setHelperText("Dostawa zwiększa stan magazynu");
        Forms.dialog("Przyjęcie na stan: " + name, amount, "Przyjmij", () -> {
            BigDecimal value = amount.getValue();
            if (value == null || value.signum() <= 0) {
                Feedback.error("Podaj ilość większą od zera.");
                return false;
            }
            if (Feedback.run(staff, () -> save.accept(new AmountRequest(value)))) {
                Feedback.success("Przyjęto " + Formats.number(value) + " " + unit + ": " + name);
                reload();
                return true;
            }
            return false;
        });
    }

    private void photos(Product product) {
        PhotosDialog dialog = new PhotosDialog(management, staff, product, shell);
        dialog.addOpenedChangeListener(event -> {
            if (!event.isOpened()) {
                reload();
            }
        });
        dialog.open();
    }

    private void trash(String area, long id, String name) {
        Forms.confirm("Przenieść do kosza?", "„" + name + "” zniknie z magazynu i ze sklepu. Kierownictwo może "
                + "przywrócić go z kosza.", "Do kosza", true, () -> {
                    if (Feedback.run(staff, () -> management.trash(area, id))) {
                        Feedback.success("Przeniesiono do kosza: " + name);
                        reload();
                    }
                });
    }

    private void reload() {
        Feedback.load(staff, client::products).ifPresent(list -> allProducts = list);
        if (canSeeMaterials) {
            Feedback.load(staff, client::materials).ifPresent(list -> allMaterials = list);
        }
        applyFilter();
    }

    private void applyFilter() {
        String query = search.getValue() == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        products.setItems(allProducts.stream().filter(p -> matches(query, p.name(), p.sku(), p.location())).toList());
        materials.setItems(allMaterials.stream().filter(m -> matches(query, m.name(), m.material(), m.location()))
                .toList());
    }

    static boolean matches(String query, String... values) {
        if (query.isEmpty()) {
            return true;
        }
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
        }
        return false;
    }
}
