package pl.warstwa.app.data.remote;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import okhttp3.CertificatePinner;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import pl.warstwa.app.BuildConfig;
import pl.warstwa.app.data.session.SessionManager;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static volatile ApiClient instance;

    private final Gson gson;
    private final WarstwaApi api;

    private ApiClient(Context context) {
        this.gson = new GsonBuilder().create();
        SessionManager sessionManager = SessionManager.getInstance(context);

        OkHttpClient.Builder okHttp = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(sessionManager));

        String pin = BuildConfig.API_CERT_PIN;
        HttpUrl baseUrl = HttpUrl.parse(BuildConfig.API_BASE_URL);
        if (pin != null && !pin.isBlank() && baseUrl != null) {
            CertificatePinner pinner = new CertificatePinner.Builder()
                    .add(baseUrl.host(), pin.trim())
                    .build();
            okHttp.certificatePinner(pinner);
        }

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(okHttp.build())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        this.api = retrofit.create(WarstwaApi.class);
    }

    public static ApiClient getInstance(Context context) {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) {
                    instance = new ApiClient(context);
                }
            }
        }
        return instance;
    }

    public WarstwaApi api() {
        return api;
    }

    public Gson gson() {
        return gson;
    }
}