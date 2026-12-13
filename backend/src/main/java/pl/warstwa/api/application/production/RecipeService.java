package pl.warstwa.api.application.production;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.application.inventory.ProductService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.production.ProductionPlanner;
import pl.warstwa.api.domain.production.ProductionRun;
import pl.warstwa.api.domain.production.Recipe;
import pl.warstwa.api.infrastructure.persistence.ProductionRunRepository;
import pl.warstwa.api.infrastructure.persistence.RecipeRepository;

import java.time.Clock;

@Service
public class RecipeService extends SoftDeleteCrudService<Recipe> {

    private final RecipeRepository repository;
    private final ProductionRunRepository runRepository;
    private final ProductService productService;
    private final MaterialService materialService;
    private final ProductionPlanner planner;

    public RecipeService(RecipeRepository repository, ProductionRunRepository runRepository,
                         ProductService productService, MaterialService materialService,
                         ProductionPlanner planner, Clock clock) {
        super(repository, clock, "Receptura");
        this.repository = repository;
        this.runRepository = runRepository;
        this.productService = productService;
        this.materialService = materialService;
        this.planner = planner;
    }

    @Transactional
    public Recipe create(RecipeCommand command) {
        Recipe recipe = new Recipe(productService.getActive(command.productId()));
        addLines(recipe, command);
        return repository.save(recipe);
    }

    @Transactional
    public Recipe update(Long id, RecipeCommand command) {
        Recipe recipe = getActive(id);
        recipe.changeProduct(productService.getActive(command.productId()));
        recipe.clearItems();
        repository.flush();
        addLines(recipe, command);
        return recipe;
    }

    public RecipePlan plan(Recipe recipe) {
        return new RecipePlan(planner.maxProducible(recipe), planner.bottleneck(recipe));
    }

    @Transactional
    public ProductionRun produce(Long id, int units, String performedBy) {
        Recipe recipe = getActive(id);
        planner.produce(recipe, units);
        return runRepository.save(new ProductionRun(recipe, units, performedBy));
    }

    private void addLines(Recipe recipe, RecipeCommand command) {
        if (command.lines() == null || command.lines().isEmpty()) {
            throw new InvalidOperationException("Receptura musi mieć co najmniej jeden składnik");
        }
        command.lines().forEach(line ->
                recipe.addItem(materialService.getActive(line.materialId()), line.amountPerUnit()));
    }
}
