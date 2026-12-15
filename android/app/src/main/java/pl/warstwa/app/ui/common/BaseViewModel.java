package pl.warstwa.app.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.common.UiMessage;

/** Wspólna obsługa operacji w tle: wskaźnik pracy, komunikaty błędów i sprzątanie obserwatorów. */
public abstract class BaseViewModel extends ViewModel {

    private final MutableLiveData<Event<UiMessage>> messages = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final List<Runnable> pendingCleanups = new ArrayList<>();
    private int runningOperations;

    public LiveData<Event<UiMessage>> messages() {
        return messages;
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    protected void showMessage(UiMessage message) {
        messages.setValue(new Event<>(message));
    }

    /** Śledzi operację do końca: przy błędzie pokazuje komunikat, przy sukcesie wywołuje {@code onSuccess}. */
    protected <T> void track(LiveData<Resource<T>> operation, Consumer<T> onSuccess) {
        setRunning(+1);
        Observer<Resource<T>> observer = new Observer<>() {
            @Override
            public void onChanged(Resource<T> resource) {
                if (resource.isLoading()) {
                    return;
                }
                operation.removeObserver(this);
                setRunning(-1);
                if (resource.isError()) {
                    showMessage(UiMessage.text(resource.message()));
                } else {
                    onSuccess.accept(resource.data());
                }
            }
        };
        operation.observeForever(observer);
        pendingCleanups.add(() -> operation.removeObserver(observer));
    }

    private void setRunning(int delta) {
        runningOperations += delta;
        busy.setValue(runningOperations > 0);
    }

    @Override
    protected void onCleared() {
        pendingCleanups.forEach(Runnable::run);
        pendingCleanups.clear();
    }
}
