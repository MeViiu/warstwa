package pl.warstwa.app.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.warstwa.app.data.local.AppDatabase;
import pl.warstwa.app.data.remote.ApiClient;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.data.repository.PhotoRepository;
import pl.warstwa.app.data.repository.PrinterRepository;
import pl.warstwa.app.data.repository.ProductionRepository;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.inventory.ProductPhotosViewModel;
import pl.warstwa.app.ui.login.LoginViewModel;
import pl.warstwa.app.ui.printers.PrintersViewModel;
import pl.warstwa.app.ui.production.ProductionViewModel;
import pl.warstwa.app.ui.trash.TrashViewModel;

/** Singleton tworzący ViewModele z ich repozytoriami (ręczne wstrzykiwanie zależności). */
public final class ViewModelFactory implements ViewModelProvider.Factory {

    private static volatile ViewModelFactory instance;

    private final AuthRepository authRepository;
    private final InventoryRepository inventoryRepository;
    private final PhotoRepository photoRepository;
    private final ProductionRepository productionRepository;
    private final PrinterRepository printerRepository;

    private ViewModelFactory(Application application) {
        ApiClient client = ApiClient.getInstance(application);
        AppDatabase database = AppDatabase.getInstance(application);
        authRepository = new AuthRepository(client.api(), client.gson(), SessionManager.getInstance(application));
        inventoryRepository = new InventoryRepository(client.api(), client.gson(), database.materialDao(), database.productDao());
        photoRepository = new PhotoRepository(application, client.api(), client.gson());
        productionRepository = new ProductionRepository(client.api(), client.gson(), database.recipeDao());
        printerRepository = new PrinterRepository(client.api(), client.gson());
    }

    public static ViewModelFactory getInstance(Application application) {
        if (instance == null) {
            synchronized (ViewModelFactory.class) {
                if (instance == null) {
                    instance = new ViewModelFactory(application);
                }
            }
        }
        return instance;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass == LoginViewModel.class) {
            return (T) new LoginViewModel(authRepository);
        }
        if (modelClass == InventoryViewModel.class) {
            return (T) new InventoryViewModel(inventoryRepository);
        }
        if (modelClass == TrashViewModel.class) {
            return (T) new TrashViewModel(inventoryRepository);
        }
        if (modelClass == ProductPhotosViewModel.class) {
            return (T) new ProductPhotosViewModel(photoRepository);
        }
        if (modelClass == ProductionViewModel.class) {
            return (T) new ProductionViewModel(productionRepository);
        }
        if (modelClass == PrintersViewModel.class) {
            return (T) new PrintersViewModel(printerRepository);
        }
        throw new IllegalArgumentException("Nieznany ViewModel: " + modelClass.getName());
    }
}