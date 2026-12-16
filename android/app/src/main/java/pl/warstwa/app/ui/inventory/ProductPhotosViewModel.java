package pl.warstwa.app.ui.inventory;

import android.graphics.Bitmap;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.repository.PhotoRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Galeria jednego produktu. Pierwsze zdjęcie jest zdjęciem głównym w sklepie. */
public final class ProductPhotosViewModel extends BaseViewModel {

    private final PhotoRepository repository;
    private final MutableLiveData<List<Long>> photos = new MutableLiveData<>(Collections.emptyList());
    private long productId;

    public ProductPhotosViewModel(PhotoRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<Long>> photos() {
        return photos;
    }

    public void load(long id) {
        productId = id;
        refresh();
    }

    public void refresh() {
        track(repository.imageIds(productId), photos::setValue);
    }

    public void upload(Uri photo) {
        track(repository.upload(productId, photo), ids -> {
            photos.setValue(ids);
            showMessage(UiMessage.text("Dodano zdjęcie (" + ids.size() + ")"));
        });
    }

    public void makeMain(long imageId) {
        track(repository.makeMain(productId, imageId), ids -> {
            photos.setValue(ids);
            showMessage(UiMessage.text("Zdjęcie jest teraz główne w sklepie"));
        });
    }

    public void remove(long imageId) {
        track(repository.remove(productId, imageId), ids -> {
            photos.setValue(ids);
            showMessage(UiMessage.text("Usunięto zdjęcie"));
        });
    }

    public void thumbnail(long imageId, Consumer<Bitmap> onLoaded) {
        repository.thumbnail(imageId, onLoaded);
    }
}
