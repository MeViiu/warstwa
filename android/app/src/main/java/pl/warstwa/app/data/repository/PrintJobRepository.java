package pl.warstwa.app.data.repository;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import okhttp3.ResponseBody;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.PricingDto;
import pl.warstwa.app.data.remote.dto.PrintJobStatusRequest;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.remote.dto.RefundRequest;
import pl.warstwa.app.domain.PrintJobStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Zlecenia druku z plików klientów, podglądy płyt, zwroty oraz konfiguracja cennika. */
public class PrintJobRepository extends BaseRepository {

    private final WarstwaApi api;
    private final ExecutorService decodeExecutor = Executors.newCachedThreadPool();

    public PrintJobRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<PrintRequestDto>>> requests() {
        return execute(api.getPrintRequests());
    }

    public LiveData<Resource<PrintRequestDto>> changeStatus(long id, PrintJobStatus next, String note) {
        String cleanNote = note == null || note.trim().isEmpty() ? null : note.trim();
        return execute(api.changePrintRequestStatus(id, new PrintJobStatusRequest(next.name(), cleanNote)));
    }

    public LiveData<Resource<RefundDto>> refund(long id, RefundRequest request) {
        return execute(api.refundPrintRequest(id, request));
    }

    public LiveData<Resource<PricingDto>> pricing() {
        return execute(api.getPricing());
    }

    public LiveData<Resource<PricingDto>> savePricing(PricingDto pricing) {
        return execute(api.updatePricing(pricing));
    }

    public void plateThumbnail(long requestId, int plate, Consumer<Bitmap> onLoaded) {
        api.getPrintRequestPlateThumbnail(requestId, plate).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    onLoaded.accept(null);
                    return;
                }
                decodeExecutor.execute(() -> {
                    try (ResponseBody body = response.body()) {
                        byte[] bytes = body.bytes();
                        onLoaded.accept(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                    } catch (IOException e) {
                        onLoaded.accept(null);
                    }
                });
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                onLoaded.accept(null);
            }
        });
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