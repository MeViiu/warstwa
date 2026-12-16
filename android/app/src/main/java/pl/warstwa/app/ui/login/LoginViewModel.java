package pl.warstwa.app.ui.login;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pl.warstwa.app.R;
import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class LoginViewModel extends BaseViewModel {

    private final AuthRepository repository;
    private final MutableLiveData<Event<Boolean>> loggedIn = new MutableLiveData<>();

    public LoginViewModel(AuthRepository repository) {
        this.repository = repository;
    }

    public LiveData<Event<Boolean>> loggedIn() {
        return loggedIn;
    }

    public void login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            showMessage(UiMessage.resource(R.string.login_missing_fields));
            return;
        }
        track(repository.login(username.trim(), password), response -> loggedIn.setValue(new Event<>(true)));
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
