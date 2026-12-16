package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.net.Uri;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.repository.PhotoRepository;
import pl.warstwa.app.ui.inventory.ProductPhotosViewModel;

public class ProductPhotosViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final PhotoRepository repository = mock(PhotoRepository.class);
    private final ProductPhotosViewModel viewModel = new ProductPhotosViewModel(repository);

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private static MutableLiveData<Resource<List<Long>>> ids(Long... ids) {
        return new MutableLiveData<>(Resource.success(Arrays.asList(ids)));
    }

    @Test
    public void loadsGalleryOfProduct() {
        when(repository.imageIds(5)).thenReturn(ids(3L, 4L));

        viewModel.load(5);

        assertEquals(Arrays.asList(3L, 4L), latest(viewModel.photos()));
    }

    @Test
    public void uploadAddsPhotoAndReportsCount() {
        Uri photo = mock(Uri.class);
        when(repository.imageIds(5)).thenReturn(ids());
        when(repository.upload(5, photo)).thenReturn(ids(9L));
        viewModel.load(5);

        viewModel.upload(photo);

        assertEquals(Collections.singletonList(9L), latest(viewModel.photos()));
        assertEquals("Dodano zdjęcie (1)", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void mainPhotoAndRemovalUpdateOrder() {
        when(repository.imageIds(5)).thenReturn(ids(3L, 4L));
        when(repository.makeMain(5, 4)).thenReturn(ids(4L, 3L));
        when(repository.remove(5, 3)).thenReturn(ids(4L));
        viewModel.load(5);

        viewModel.makeMain(4);
        assertEquals(Arrays.asList(4L, 3L), latest(viewModel.photos()));

        viewModel.remove(3);
        assertEquals(Collections.singletonList(4L), latest(viewModel.photos()));
        assertEquals("Usunięto zdjęcie", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void serverErrorIsShownAndGalleryStays() {
        when(repository.imageIds(5)).thenReturn(ids(3L));
        when(repository.remove(5, 3)).thenReturn(new MutableLiveData<>(Resource.error("Nie znaleziono rekordu.")));
        viewModel.load(5);

        viewModel.remove(3);

        assertEquals(Collections.singletonList(3L), latest(viewModel.photos()));
        assertEquals("Nie znaleziono rekordu.", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertTrue(latest(viewModel.busy()) == Boolean.FALSE);
    }
}
