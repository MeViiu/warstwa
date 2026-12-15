package pl.warstwa.app.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.warstwa.app.data.local.AppDatabase;
import pl.warstwa.app.data.remote.ApiClient;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.login.LoginViewModel;

/** Singleton tworzący ViewModele z ich repozytoriami (ręczne wstrzykiwanie zależności). */
public final class ViewModelFactory implements ViewModelProvider.Factory {

    private static volatile ViewModelFactory instance;

    private final AuthRepository authRepository;
    private final InventoryRepository inventoryRepository;

    private ViewModelFactory(Application application) {
        ApiClient client = ApiClient.getInstance(application);
        AppDatabase database = AppDatabase.getInstance(application);
        authRepository = new AuthRepository(client.api(), client.gson(), SessionManager.getInstance(application));
        inventoryRepository = new InventoryRepository(client.api(), client.gson(), database.materialDao(), database.productDao());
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
        throw new IllegalArgumentException("Nieznany ViewModel: " + modelClass.getName());
    }
}