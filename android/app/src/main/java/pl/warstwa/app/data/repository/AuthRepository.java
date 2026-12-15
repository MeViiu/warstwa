package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.LoginRequest;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.data.session.StaffRole;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository extends BaseRepository {

    private final WarstwaApi api;
    private final SessionManager sessionManager;

    public AuthRepository(WarstwaApi api, Gson gson, SessionManager sessionManager) {
        super(gson);
        this.api = api;
        this.sessionManager = sessionManager;
    }

    public LiveData<Resource<LoginResponse>> login(String username, String password) {
        MutableLiveData<Resource<LoginResponse>> result = new MutableLiveData<>(Resource.loading());
        api.login(new LoginRequest(username, password)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().token != null) {
                    LoginResponse body = response.body();
                    sessionManager.saveSession(
                            body.token,
                            body.username != null ? body.username : username,
                            body.fullName != null ? body.fullName : username,
                            StaffRole.fromName(body.role));
                    result.postValue(Resource.success(body));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    public void logout() {
        sessionManager.clear();
    }

    public boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }

    public StaffRole currentRole() {
        return sessionManager.role();
    }
}