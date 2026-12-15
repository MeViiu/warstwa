package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.DiscountRequest;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Kody rabatowe: lista, zapis (nowy lub edycja) i przeniesienie do kosza. */
public class DiscountRepository extends BaseRepository {

    private final WarstwaApi api;

    public DiscountRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<DiscountDto>>> codes() {
        return execute(api.getDiscountCodes());
    }

    public LiveData<Resource<DiscountDto>> save(Long id, DiscountRequest request) {
        return execute(id == null ? api.createDiscountCode(request) : api.updateDiscountCode(id, request));
    }

    public LiveData<Resource<Void>> moveToTrash(long id) {
        MutableLiveData<Resource<Void>> result = new MutableLiveData<>(Resource.loading());
        api.deleteDiscountCode(id).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    result.postValue(Resource.success(null));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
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