package pl.warstwa.app.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Raporty sprzedaży oraz zapis eksportowanego pliku CSV w prywatnym katalogu aplikacji. */
public class ReportRepository extends BaseRepository {

    private final Context context;
    private final WarstwaApi api;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    public ReportRepository(Context context, WarstwaApi api, Gson gson) {
        super(gson);
        this.context = context.getApplicationContext();
        this.api = api;
    }

    public LiveData<Resource<SalesReportDto>> report(LocalDate from, LocalDate to) {
        MutableLiveData<Resource<SalesReportDto>> result = new MutableLiveData<>(Resource.loading());
        api.getSalesReport(from.toString(), to.toString()).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<SalesReportDto> call, @NonNull Response<SalesReportDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<SalesReportDto> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    public LiveData<Resource<File>> exportCsv(LocalDate from, LocalDate to) {
        MutableLiveData<Resource<File>> result = new MutableLiveData<>(Resource.loading());
        api.exportSalesReportCsv(from.toString(), to.toString()).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    result.postValue(Resource.error(parseError(response)));
                    return;
                }
                ioExecutor.execute(() -> {
                    try (ResponseBody body = response.body()) {
                        File directory = new File(context.getCacheDir(), "photos");
                        if (!directory.isDirectory() && !directory.mkdirs()) {
                            throw new IOException("Brak dostępu do katalogu");
                        }
                        File file = new File(directory, "raport-warstwa-" + from + "-" + to + ".csv");
                        try (FileOutputStream out = new FileOutputStream(file)) {
                            out.write(body.bytes());
                        }
                        result.postValue(Resource.success(file));
                    } catch (IOException e) {
                        result.postValue(Resource.error("Nie udało się zapisać pliku CSV"));
                    }
                });
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}