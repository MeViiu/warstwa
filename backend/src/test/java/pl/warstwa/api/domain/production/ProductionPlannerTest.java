package pl.warstwa.api.domain.production;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InsufficientStockException;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Product;

import java.math.BigDecimal;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Przykład z projektu: brelok = 9 g PLA + kółko + łańcuszek. Ogranicza 37 kółek. */
class ProductionPlannerTest {

    private final ProductionPlanner planner = new ProductionPlanner();

    private Filament pla;
    private Accessory rings;
    private Accessory chains;
    private Product keyring;
    private Recipe recipe;

    @BeforeEach
    void setUp() {
        pla = new Filament("PLA czarny", FilamentMaterial.PLA, "#000000", new BigDecimal("3740"), BigDecimal.ZERO, null);
        rings = new Accessory("Kółko 25 mm", null, new BigDecimal("37"), BigDecimal.ZERO, null);
        chains = new Accessory("Łańcuszek", null, new BigDecimal("220"), BigDecimal.ZERO, null);
        keyring = new Product("BRL", "Brelok z logo", new BigDecimal("15"), new BigDecimal("12"), BigDecimal.ZERO, null);
        recipe = new Recipe(keyring);
        recipe.addItem(pla, new BigDecimal("9"));
        recipe.addItem(rings, BigDecimal.ONE);
        recipe.addItem(chains, BigDecimal.ONE);
    }

    @Test
    void maxProducibleIsLimitedByScarcestMaterial() {
        assertThat(planner.maxProducible(recipe)).isEqualTo(37);
        assertThat(planner.bottleneck(recipe)).isSameAs(rings);
    }

    @Test
    void maxProducibleRoundsDown() {
        pla.correctQuantity(new BigDecimal("26"));

        assertThat(planner.maxProducible(recipe)).isEqualTo(2);
        assertThat(planner.bottleneck(recipe)).isSameAs(pla);
    }

    @Test
    void produceConsumesMaterialsAndAddsFinishedProducts() {
        planner.produce(recipe, 10);

        assertThat(pla.getQuantity()).isEqualByComparingTo("3650");
        assertThat(rings.getQuantity()).isEqualByComparingTo("27");
        assertThat(chains.getQuantity()).isEqualByComparingTo("210");
        assertThat(keyring.getQuantity()).isEqualByComparingTo("22");
    }

    @Test
    void produceExactlyMaximumIsAllowed() {
        planner.produce(recipe, 37);

        assertThat(rings.getQuantity()).isEqualByComparingTo("0");
    }

    @Test
    void produceMoreThanPossibleChangesNothing() {
        assertThatThrownBy(() -> planner.produce(recipe, 38))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Za mało: Kółko 25 mm (potrzeba 38 szt., dostępne 37 szt.)");
        assertThat(pla.getQuantity()).isEqualByComparingTo("3740");
        assertThat(keyring.getQuantity()).isEqualByComparingTo("12");
    }

    @Test
    void produceRequiresPositiveUnits() {
        assertThatThrownBy(() -> planner.produce(recipe, 0)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void materialInTrashBlocksProduction() {
        chains.softDelete(Clock.systemUTC());

        assertThat(planner.maxProducible(recipe)).isZero();
        assertThatThrownBy(() -> planner.produce(recipe, 1))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Materiał Łańcuszek jest w koszu");
    }

    @Test
    void emptyRecipeCannotBePlanned() {
        Recipe empty = new Recipe(keyring);

        assertThatThrownBy(() -> planner.maxProducible(empty))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Receptura nie ma składników");
    }

    @Test
    void recipeRejectsDuplicateMaterial() {
        assertThatThrownBy(() -> recipe.addItem(pla, BigDecimal.ONE))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("PLA czarny");
    }

    @Test
    void recipeRejectsNonPositiveAmount() {
        Recipe other = new Recipe(keyring);

        assertThatThrownBy(() -> other.addItem(pla, BigDecimal.ZERO)).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> other.addItem(null, BigDecimal.ONE)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void recipeRequiresProduct() {
        assertThatThrownBy(() -> new Recipe(null)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void clearItemsRemovesAllLines() {
        recipe.clearItems();

        assertThat(recipe.getItems()).isEmpty();
    }

    @Test
    void recipeItemComputesRequiredAmount() {
        RecipeItem plaLine = recipe.getItems().get(0);

        assertThat(plaLine.requiredFor(3)).isEqualByComparingTo("27");
        assertThat(plaLine.getAmountPerUnit()).isEqualByComparingTo("9");
    }
}
