package pl.warstwa.app.ui.printjobs;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Optional;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.repository.PrintJobRepository;
import pl.warstwa.app.domain.PricingForm;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Cennik druku z plików: wczytanie, sprawdzenie i zapis. */
public final class PricingViewModel extends BaseViewModel {

    private final PrintJobRepository repository;
    private final MutableLiveData<PricingForm> form = new MutableLiveData<>();

    public PricingViewModel(PrintJobRepository repository) {
        this.repository = repository;
    }

    public LiveData<PricingForm> form() {
        return form;
    }

    public void load() {
        track(repository.pricing(), pricing -> form.setValue(PricingForm.from(pricing)));
    }

    public void save(PricingForm edited) {
        Optional<String> error = edited.validate();
        if (error.isPresent()) {
            showMessage(UiMessage.text(error.get()));
            return;
        }
        track(repository.savePricing(edited.toDto()), saved -> {
            form.setValue(PricingForm.from(saved));
            showMessage(UiMessage.text("Zapisano cennik. Nowe wyceny w sklepie liczą się już według niego."));
        });
    }
}
