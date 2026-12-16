package pl.warstwa.app.ui.production;

import androidx.lifecycle.LiveData;

import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.data.repository.ProductionRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class ProductionViewModel extends BaseViewModel {

    private final ProductionRepository repository;
    private final LiveData<List<RecipeWithItems>> recipes;

    public ProductionViewModel(ProductionRepository repository) {
        this.repository = repository;
        this.recipes = repository.observeRecipes();
    }

    public LiveData<List<RecipeWithItems>> recipes() {
        return recipes;
    }

    public void refresh() {
        track(repository.refresh(), ignored -> { });
    }

    /** Zlecenie produkcji: serwer odpisuje materiały i przyjmuje gotowe sztuki do magazynu sprzedażowego. */
    public void produce(long recipeId, int units) {
        track(repository.produce(recipeId, units), run -> {
            showMessage(UiMessage.resource(R.string.production_done, run.units()));
            refresh();
        });
    }
}
