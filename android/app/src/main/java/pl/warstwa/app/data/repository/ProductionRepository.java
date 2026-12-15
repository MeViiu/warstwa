package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.local.dao.RecipeDao;
import pl.warstwa.app.data.local.entity.RecipeEntity;
import pl.warstwa.app.data.local.entity.RecipeItemEntity;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.ProduceRequest;
import pl.warstwa.app.data.remote.dto.ProductionRunDto;
import pl.warstwa.app.data.remote.dto.RecipeDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Receptury produkcyjne w pamięci Room oraz zlecanie produkcji na serwerze. */
public class ProductionRepository extends BaseRepository {

    private final WarstwaApi api;
    private final RecipeDao recipeDao;
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    public ProductionRepository(WarstwaApi api, Gson gson, RecipeDao recipeDao) {
        super(gson);
        this.api = api;
        this.recipeDao = recipeDao;
    }

    public LiveData<List<RecipeWithItems>> observeRecipes() {
        return recipeDao.observeAll();
    }

    public LiveData<Resource<Void>> refresh() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        api.getRecipes().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<RecipeDto>> call, @NonNull Response<List<RecipeDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<RecipeEntity> recipes = new ArrayList<>(response.body().size());
                    List<RecipeItemEntity> items = new ArrayList<>();
                    for (RecipeDto dto : response.body()) {
                        recipes.add(dto.toEntity());
                        items.addAll(dto.toItemEntities());
                    }
                    dbExecutor.execute(() -> {
                        recipeDao.replaceAll(recipes, items);
                        result.postValue(Resource.success(null));
                    });
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<RecipeDto>> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    public LiveData<Resource<ProductionRunDto>> produce(long recipeId, int units) {
        MutableLiveData<Resource<ProductionRunDto>> result = new MutableLiveData<>(Resource.loading());
        api.produce(recipeId, new ProduceRequest(units)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ProductionRunDto> call, @NonNull Response<ProductionRunDto> response) {
                if (response.isSuccessful()) {
                    ProductionRunDto body = response.body() != null
                            ? response.body()
                            : new ProductionRunDto(recipeId, units);
                    result.postValue(Resource.success(body));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductionRunDto> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}