package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.PrinterStatusDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Pobiera bieżące statusy drukarek Bambu Lab z serwera. */
public class PrinterRepository extends BaseRepository {

    private final WarstwaApi api;

    public PrinterRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<PrinterStatusDto>>> statuses() {
        MutableLiveData<Resource<List<PrinterStatusDto>>> result = new MutableLiveData<>(Resource.loading());
        api.getPrinterStatuses().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<PrinterStatusDto>> call, @NonNull Response<List<PrinterStatusDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<PrinterStatusDto>> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}