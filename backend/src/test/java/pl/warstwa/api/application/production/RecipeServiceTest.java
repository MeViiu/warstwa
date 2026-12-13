package pl.warstwa.api.application.production;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.production.ProductionPlanner;
import pl.warstwa.api.domain.production.ProductionRun;
import pl.warstwa.api.domain.production.Recipe;
import pl.warstwa.api.infrastructure.persistence.ProductionRunRepository;
import pl.warstwa.api.infrastructure.persistence.RecipeRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock
    private RecipeRepository repository;
    @Mock
    private ProductionRunRepository runs;
    @Mock
    private ProductService products;
    @Mock
    private MaterialService materials;

    private final Product keyring = new Product("BRL", "Brelok", BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ONE, null);
    private final Accessory ring = new Accessory("Kółko", "Montaż", new BigDecimal("40"), BigDecimal.TEN, null);

    private RecipeService service() {
        return new RecipeService(repository, runs, products, materials, new ProductionPlanner(), Clock.systemUTC());
    }

    private RecipeCommand command() {
        return new RecipeCommand(1L, List.of(new RecipeCommand.Line(2L, BigDecimal.ONE)));
    }

    @Test
    void createBuildsRecipeFromProductAndMaterials() {
        when(products.getActive(1L)).thenReturn(keyring);
        when(materials.getActive(2L)).thenReturn(ring);
        when(repository.save(any(Recipe.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Recipe recipe = service().create(command());

        assertThat(recipe.getProduct()).isSameAs(keyring);
        assertThat(recipe.getItems()).hasSize(1);
    }

    @Test
    void recipeWithoutIngredientsIsRejected() {
        when(products.getActive(1L)).thenReturn(keyring);

        assertThatThrownBy(() -> service().create(new RecipeCommand(1L, List.of())))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Receptura musi mieć co najmniej jeden składnik");
        assertThatThrownBy(() -> service().create(new RecipeCommand(1L, null)))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void updateReplacesIngredientsAfterFlushingTheOldOnes() {
        Recipe recipe = new Recipe(keyring);
        recipe.addItem(ring, new BigDecimal("5"));
        when(repository.findByIdAndDeletedAtIsNull(9L)).thenReturn(Optional.of(recipe));
        when(products.getActive(1L)).thenReturn(keyring);
        when(materials.getActive(2L)).thenReturn(ring);

        service().update(9L, command());

        verify(repository).flush();
        assertThat(recipe.getItems()).hasSize(1);
        assertThat(recipe.getItems().get(0).getAmountPerUnit()).isEqualByComparingTo("1");
    }

    @Test
    void planShowsCapacityAndBottleneck() {
        Recipe recipe = new Recipe(keyring);
        recipe.addItem(ring, new BigDecimal("4"));

        RecipePlan plan = service().plan(recipe);

        assertThat(plan.maxUnits()).isEqualTo(10);
        assertThat(plan.bottleneck()).isSameAs(ring);
    }

    @Test
    void produceMovesMaterialsToProductsAndRecordsRun() {
        Recipe recipe = new Recipe(keyring);
        recipe.addItem(ring, new BigDecimal("2"));
        when(repository.findByIdAndDeletedAtIsNull(9L)).thenReturn(Optional.of(recipe));
        when(runs.save(any(ProductionRun.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductionRun run = service().produce(9L, 5, "operator");

        assertThat(run.getUnits()).isEqualTo(5);
        assertThat(run.getPerformedBy()).isEqualTo("operator");
        assertThat(ring.getQuantity()).isEqualByComparingTo("30");
        assertThat(keyring.getQuantity()).isEqualByComparingTo("5");
    }
}
