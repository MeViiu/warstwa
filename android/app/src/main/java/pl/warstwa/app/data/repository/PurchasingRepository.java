package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.PurchaseStatusRequest;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.domain.PurchaseStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Zaopatrzenie: braki magazynowe, dostawcy i zamówienia u dostawców. */
public class PurchasingRepository extends BaseRepository {

    private final WarstwaApi api;

    public PurchasingRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<PurchaseOrderDto>>> orders() {
        return execute(api.getPurchaseOrders());
    }

    public LiveData<Resource<List<SuggestionDto>>> suggestions() {
        return execute(api.getPurchaseSuggestions());
    }

    public LiveData<Resource<List<SupplierDto>>> suppliers() {
        return execute(api.getSuppliers());
    }

    public LiveData<Resource<SupplierDto>> createSupplier(SupplierRequest request) {
        return execute(api.createSupplier(request));
    }

    public LiveData<Resource<PurchaseOrderDto>> createFromSuggestions(long supplierId) {
        return execute(api.createPurchaseFromSuggestions(supplierId));
    }

    public LiveData<Resource<PurchaseOrderDto>> changeStatus(long orderId, PurchaseStatus next) {
        return execute(api.changePurchaseOrderStatus(orderId, new PurchaseStatusRequest(next.name())));
    }

    private <T> LiveData<Resource<T>> execute(Call<T> call) {
        MutableLiveData<Resource<T>> result = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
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