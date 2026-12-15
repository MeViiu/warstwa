package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.google.gson.Gson;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.local.dao.MaterialDao;
import pl.warstwa.app.data.local.dao.ProductDao;
import pl.warstwa.app.data.local.entity.MaterialEntity;
import pl.warstwa.app.data.local.entity.ProductEntity;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.MaterialDto;
import pl.warstwa.app.data.remote.dto.MaterialRequest;
import pl.warstwa.app.data.remote.dto.ProductDto;
import pl.warstwa.app.data.remote.dto.ProductRequest;
import pl.warstwa.app.data.remote.dto.StockAdjustmentRequest;
import pl.warstwa.app.data.remote.dto.TrashDto;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Synchronizuje magazyn produkcyjny i sprzedażowy z bazą Room oraz obsługuje kosz. */
public class InventoryRepository extends BaseRepository {

    private final WarstwaApi api;
    private final MaterialDao materialDao;
    private final ProductDao productDao;
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    public InventoryRepository(WarstwaApi api, Gson gson, MaterialDao materialDao, ProductDao productDao) {
        super(gson);
        this.api = api;
        this.materialDao = materialDao;
        this.productDao = productDao;
    }

    public LiveData<List<InventoryItem>> observeMaterials() {
        return Transformations.map(materialDao.observeAll(), entities -> {
            List<InventoryItem> items = new ArrayList<>(entities.size());
            for (MaterialEntity entity : entities) {
                items.add(entity.toDomain());
            }
            return items;
        });
    }

    public LiveData<List<InventoryItem>> observeProducts() {
        return Transformations.map(productDao.observeAll(), entities -> {
            List<InventoryItem> items = new ArrayList<>(entities.size());
            for (ProductEntity entity : entities) {
                items.add(entity.toDomain());
            }
            return items;
        });
    }

    public LiveData<Resource<Void>> refresh(Warehouse warehouse) {
        if (warehouse == Warehouse.SALES) {
            return refreshProducts();
        }
        return refreshMaterials();
    }

    private LiveData<Resource<Void>> refreshMaterials() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        api.getMaterials().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<MaterialDto>> call, @NonNull Response<List<MaterialDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MaterialEntity> entities = new ArrayList<>(response.body().size());
                    for (MaterialDto dto : response.body()) {
                        entities.add(dto.toEntity());
                    }
                    dbExecutor.execute(() -> {
                        materialDao.replaceAll(entities);
                        result.postValue(Resource.success(null));
                    });
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<MaterialDto>> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    private LiveData<Resource<Void>> refreshProducts() {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        api.getProducts().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<ProductDto>> call, @NonNull Response<List<ProductDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<ProductEntity> entities = new ArrayList<>(response.body().size());
                    for (ProductDto dto : response.body()) {
                        entities.add(dto.toEntity());
                    }
                    dbExecutor.execute(() -> {
                        productDao.replaceAll(entities);
                        result.postValue(Resource.success(null));
                    });
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<ProductDto>> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    public LiveData<Resource<Void>> saveMaterial(Long id, MaterialRequest request) {
        Call<MaterialDto> call = id == null ? api.createMaterial(request) : api.updateMaterial(id, request);
        return thenRefresh(call, Warehouse.PRODUCTION);
    }

    public LiveData<Resource<Void>> saveProduct(Long id, ProductRequest request) {
        Call<ProductDto> call = id == null ? api.createProduct(request) : api.updateProduct(id, request);
        return thenRefresh(call, Warehouse.SALES);
    }

    public LiveData<Resource<Void>> restock(InventoryItem item, BigDecimal amount) {
        StockAdjustmentRequest req = new StockAdjustmentRequest(amount, "Przyjęcie na stan w aplikacji");
        if (item instanceof MaterialItem) {
            return thenRefresh(api.adjustMaterialStock(item.getId(), req), Warehouse.PRODUCTION);
        }
        return thenRefresh(api.adjustProductStock(item.getId(), req), Warehouse.SALES);
    }

    public LiveData<Resource<Void>> moveToTrash(InventoryItem item) {
        if (item instanceof MaterialItem) {
            return thenRefresh(api.deleteMaterial(item.getId()), Warehouse.PRODUCTION);
        }
        return thenRefresh(api.deleteProduct(item.getId()), Warehouse.SALES);
    }

    public LiveData<Resource<List<TrashEntry>>> trash(Warehouse warehouse) {
        MutableLiveData<Resource<List<TrashEntry>>> result = new MutableLiveData<>(Resource.loading());
        Call<List<TrashDto>> call = warehouse == Warehouse.SALES ? api.getProductsTrash() : api.getMaterialsTrash();
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<TrashDto>> c, @NonNull Response<List<TrashDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<TrashEntry> entries = new ArrayList<>(response.body().size());
                    for (TrashDto dto : response.body()) {
                        entries.add(dto.toDomain(warehouse));
                    }
                    result.postValue(Resource.success(entries));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<TrashDto>> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    public LiveData<Resource<Void>> restore(TrashEntry entry) {
        Call<Void> call = entry.warehouse() == Warehouse.SALES
                ? api.restoreProduct(entry.id())
                : api.restoreMaterial(entry.id());
        return thenRefresh(call, entry.warehouse());
    }

    public LiveData<Resource<Void>> deletePermanently(TrashEntry entry) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        Call<Void> call = entry.warehouse() == Warehouse.SALES
                ? api.deleteProductPermanently(entry.id())
                : api.deleteMaterialPermanently(entry.id());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    result.postValue(Resource.success(null));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    private <T> LiveData<Resource<Void>> thenRefresh(Call<T> call, Warehouse warehouse) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (!response.isSuccessful()) {
                    result.postValue(Resource.error(parseError(response)));
                    return;
                }
                if (warehouse == Warehouse.SALES) {
                    api.getProducts().enqueue(new Callback<>() {
                        @Override
                        public void onResponse(@NonNull Call<List<ProductDto>> c2, @NonNull Response<List<ProductDto>> r2) {
                            if (r2.isSuccessful() && r2.body() != null) {
                                List<ProductEntity> entities = new ArrayList<>(r2.body().size());
                                for (ProductDto dto : r2.body()) {
                                    entities.add(dto.toEntity());
                                }
                                dbExecutor.execute(() -> {
                                    productDao.replaceAll(entities);
                                    result.postValue(Resource.success(null));
                                });
                            } else {
                                result.postValue(Resource.success(null));
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<List<ProductDto>> c2, @NonNull Throwable t2) {
                            result.postValue(Resource.success(null));
                        }
                    });
                } else {
                    api.getMaterials().enqueue(new Callback<>() {
                        @Override
                        public void onResponse(@NonNull Call<List<MaterialDto>> c2, @NonNull Response<List<MaterialDto>> r2) {
                            if (r2.isSuccessful() && r2.body() != null) {
                                List<MaterialEntity> entities = new ArrayList<>(r2.body().size());
                                for (MaterialDto dto : r2.body()) {
                                    entities.add(dto.toEntity());
                                }
                                dbExecutor.execute(() -> {
                                    materialDao.replaceAll(entities);
                                    result.postValue(Resource.success(null));
                                });
                            } else {
                                result.postValue(Resource.success(null));
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<List<MaterialDto>> c2, @NonNull Throwable t2) {
                            result.postValue(Resource.success(null));
                        }
                    });
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}