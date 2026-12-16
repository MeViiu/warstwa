package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.remote.dto.EmployeeRequest;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Zarządzanie kontami pracowników. */
public class EmployeeRepository extends BaseRepository {

    private final WarstwaApi api;

    public EmployeeRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<EmployeeDto>>> employees() {
        return execute(api.getEmployees());
    }

    public LiveData<Resource<EmployeeDto>> save(Long id, EmployeeRequest request) {
        return execute(id == null ? api.createEmployee(request) : api.updateEmployee(id, request));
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