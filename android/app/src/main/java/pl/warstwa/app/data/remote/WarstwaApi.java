package pl.warstwa.app.data.remote;

import pl.warstwa.app.data.remote.dto.LoginRequest;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface WarstwaApi {

    @POST("api/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);
}