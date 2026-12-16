package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.DashboardDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Pobiera dane podsumowujące na pulpit pracownika. */
public class DashboardRepository extends BaseRepository {

    private final WarstwaApi api;

    public DashboardRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<DashboardDto>> dashboard() {
        MutableLiveData<Resource<DashboardDto>> result = new MutableLiveData<>(Resource.loading());
        api.getDashboard().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<DashboardDto> call, @NonNull Response<DashboardDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<DashboardDto> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}