package pl.warstwa.app.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.warstwa.app.data.remote.ApiClient;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.session.SessionManager;

public final class ViewModelFactory implements ViewModelProvider.Factory {

    private static volatile ViewModelFactory instance;

    private final AuthRepository authRepository;

    private ViewModelFactory(Application application) {
        ApiClient client = ApiClient.getInstance(application);
        authRepository = new AuthRepository(client.api(), client.gson(), SessionManager.getInstance(application));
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
        throw new IllegalArgumentException("Nieznany ViewModel: " + modelClass.getName());
    }
}