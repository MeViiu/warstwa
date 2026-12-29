package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.Recipe;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Permission;
import pl.warstwa.desktop.session.Section;
import pl.warstwa.desktop.ui.format.Formats;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Produkcja z receptur: z czego jest produkt, ile sztuk da się zrobić z obecnego stanu (i co jest
 * wąskim gardłem) oraz zlecenie produkcji, które zdejmuje materiały i dodaje gotowe sztuki.
 */
@Route(value = "produkcja", layout = MainLayout.class)
@PageTitle("Produkcja – Warstwa")
@RequiresSection(Section.PRODUCTION)
public class ProductionView extends VerticalLayout {

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final boolean canProduce;
    private final Grid<Recipe> grid = new Grid<>();

    public ProductionView(ManagementClient client, CurrentStaff staff) {
        this.client = client;
        this.staff = staff;
        canProduce = staff.get().map(s -> s.may(Permission.PRODUCE)).orElse(false);
        setSizeFull();
        grid.addColumn(Recipe::productName).setHeader("Produkt").setAutoWidth(true);
        grid.addColumn(ProductionView::ingredients).setHeader("Na sztukę").setFlexGrow(1);
        grid.addColumn(Recipe::maxUnits).setHeader("Można zrobić").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(r -> r.maxUnits() == 0 ? "brak: " + Formats.text(r.bottleneck()) : Formats.text(r.bottleneck()))
                .setHeader("Wąskie gardło").setAutoWidth(true);
        if (canProduce) {
            grid.addComponentColumn(this::produceButton).setAutoWidth(true).setFlexGrow(0);
        }
        grid.setPartNameGenerator(r -> r.maxUnits() == 0 ? "low" : null);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setSizeFull();
        add(new H2("Produkcja"), new Paragraph(canProduce
                ? "Zlecenie produkcji zdejmuje materiały z magazynu i dodaje gotowe sztuki produktu."
                : "Zlecenia produkcji wydaje właściciel, kierownik albo operator."), grid);
        reload();
    }

    static String ingredients(Recipe recipe) {
        return recipe.safeItems().stream()
                .map(item -> Formats.number(item.amountPerUnit()) + " " + item.unit() + " " + item.materialName())
                .collect(Collectors.joining(", "));
    }

    private Component produceButton(Recipe recipe) {
        Button button = new Button("Produkuj", click -> produce(recipe));
        button.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
        button.setEnabled(recipe.maxUnits() > 0);
        return button;
    }

    void produce(Recipe recipe) {
        IntegerField units = Forms.integer("Ile sztuk", 1, 1, Math.max(1, recipe.maxUnits()));
        units.setHelperText("Najwyżej " + recipe.maxUnits() + " z obecnego stanu");
        Forms.dialog("Produkcja: " + recipe.productName(), units, "Produkuj", () -> {
            Optional<String> problem = problem(units.getValue(), recipe.maxUnits());
            if (problem.isPresent()) {
                Feedback.error(problem.get());
                return false;
            }
            return Feedback.load(staff, () -> client.produce(recipe.id(), units.getValue())).map(run -> {
                Feedback.success("Wyprodukowano " + run.units() + " szt.: " + recipe.productName());
                reload();
                return true;
            }).orElse(false);
        });
    }

    static Optional<String> problem(Integer units, int max) {
        if (units == null || units < 1) {
            return Optional.of("Podaj liczbę sztuk (co najmniej 1).");
        }
        if (units > max) {
            return Optional.of("Z obecnego stanu da się zrobić najwyżej " + max + " szt.");
        }
        return Optional.empty();
    }

    private void reload() {
        Feedback.load(staff, client::recipes).ifPresent(grid::setItems);
    }
}
