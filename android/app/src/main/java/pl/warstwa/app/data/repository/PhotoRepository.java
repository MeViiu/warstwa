package pl.warstwa.app.data.repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.ProductDto;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Wysyłanie, zmiana kolejności, usuwanie i buforowane pobieranie miniatur zdjęć produktów. */
public class PhotoRepository extends BaseRepository {

    private final WarstwaApi api;
    private final PhotoEncoder encoder;
    private final ExecutorService ioExecutor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LruCache<Long, Bitmap> thumbnailCache = new LruCache<>(48);

    public PhotoRepository(Context context, WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
        this.encoder = new PhotoEncoder(context);
    }

    public LiveData<Resource<List<Long>>> imageIds(long productId) {
        return mapProductImages(api.getProduct(productId));
    }

    public LiveData<Resource<List<Long>>> upload(long productId, Uri photoUri) {
        MutableLiveData<Resource<List<Long>>> result = new MutableLiveData<>(Resource.loading());
        ioExecutor.execute(() -> {
            try {
                byte[] jpeg = encoder.encodeJpeg(photoUri);
                RequestBody body = RequestBody.create(jpeg, MediaType.parse("image/jpeg"));
                MultipartBody.Part part = MultipartBody.Part.createFormData("file", "photo.jpg", body);
                api.uploadProductImage(productId, part).enqueue(new Callback<>() {
                    @Override
                    public void onResponse(@NonNull Call<ProductDto> call, @NonNull Response<ProductDto> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            result.postValue(Resource.success(safeIds(response.body())));
                        } else {
                            result.postValue(Resource.error(parseError(response)));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ProductDto> call, @NonNull Throwable t) {
                        result.postValue(Resource.error(mapFailure(t)));
                    }
                });
            } catch (IOException e) {
                result.postValue(Resource.error("Nie udało się przetworzyć zdjęcia"));
            }
        });
        return result;
    }

    public LiveData<Resource<List<Long>>> makeMain(long productId, long imageId) {
        return mapProductImages(api.setMainProductImage(productId, imageId));
    }

    public LiveData<Resource<List<Long>>> remove(long productId, long imageId) {
        thumbnailCache.remove(imageId);
        return mapProductImages(api.deleteProductImage(productId, imageId));
    }

    public void thumbnail(long imageId, Consumer<Bitmap> onLoaded) {
        Bitmap cached = thumbnailCache.get(imageId);
        if (cached != null) {
            onLoaded.accept(cached);
            return;
        }
        api.downloadImage(imageId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    mainHandler.post(() -> onLoaded.accept(null));
                    return;
                }
                ioExecutor.execute(() -> {
                    try (ResponseBody body = response.body()) {
                        Bitmap bitmap = BitmapFactory.decodeStream(body.byteStream());
                        if (bitmap != null) {
                            thumbnailCache.put(imageId, bitmap);
                        }
                        mainHandler.post(() -> onLoaded.accept(bitmap));
                    }
                });
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                mainHandler.post(() -> onLoaded.accept(null));
            }
        });
    }

    private LiveData<Resource<List<Long>>> mapProductImages(Call<ProductDto> call) {
        MutableLiveData<Resource<List<Long>>> result = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ProductDto> c, @NonNull Response<ProductDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(safeIds(response.body())));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductDto> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }

    private static List<Long> safeIds(ProductDto dto) {
        return dto.imageIds == null ? Collections.emptyList() : dto.imageIds;
    }
}