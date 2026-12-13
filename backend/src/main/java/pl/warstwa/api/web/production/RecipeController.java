package pl.warstwa.api.web.production;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.production.RecipeService;
import pl.warstwa.api.domain.production.ProductionRun;
import pl.warstwa.api.domain.production.Recipe;
import pl.warstwa.api.infrastructure.security.CurrentUser;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/recipes")
public class RecipeController extends TrashableController<Recipe, RecipeResponse> {

    private final RecipeService service;

    public RecipeController(RecipeService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.INVENTORY_READ)
    public List<RecipeResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.INVENTORY_READ)
    public RecipeResponse get(@PathVariable Long id) {
        return toResponse(service.getActive(id));
    }

    @PostMapping
    @PreAuthorize(Roles.RECIPES_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public RecipeResponse create(@Valid @RequestBody RecipeRequest request) {
        return toResponse(service.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.RECIPES_WRITE)
    public RecipeResponse update(@PathVariable Long id, @Valid @RequestBody RecipeRequest request) {
        return toResponse(service.update(id, request.toCommand()));
    }

    /** Zlecenie produkcji: odpisuje materiały z magazynu produkcyjnego i przyjmuje sztuki do sprzedażowego. */
    @PostMapping("/{id}/produce")
    @PreAuthorize(Roles.PRODUCTION_RUN)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductionRunResponse produce(@PathVariable Long id, @Valid @RequestBody ProduceRequest request) {
        ProductionRun run = service.produce(id, request.units(), CurrentUser.username());
        return new ProductionRunResponse(run.getId(), id, run.getUnits(), run.getPerformedBy(), run.getCreatedAt());
    }

    @Override
    protected SoftDeleteCrudService<Recipe> service() {
        return service;
    }

    @Override
    protected RecipeResponse toResponse(Recipe recipe) {
        return RecipeResponse.from(recipe, service.plan(recipe));
    }

    public record ProduceRequest(@Positive int units) {
    }

    public record ProductionRunResponse(Long id, Long recipeId, int units, String performedBy, Instant createdAt) {
    }
}
