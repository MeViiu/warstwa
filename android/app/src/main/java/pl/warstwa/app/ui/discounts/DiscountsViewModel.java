package pl.warstwa.app.ui.discounts;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.repository.DiscountRepository;
import pl.warstwa.app.domain.DiscountForm;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class DiscountsViewModel extends BaseViewModel {

    private final DiscountRepository repository;
    private final MutableLiveData<List<DiscountDto>> codes = new MutableLiveData<>(Collections.emptyList());

    public DiscountsViewModel(DiscountRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<DiscountDto>> codes() {
        return codes;
    }

    public void refresh() {
        track(repository.codes(), codes::setValue);
    }

    /** @return true, gdy formularz był poprawny i poszedł do serwera */
    public boolean save(Long id, DiscountForm form) {
        Optional<String> error = form.validate();
        if (error.isPresent()) {
            showMessage(UiMessage.text(error.get()));
            return false;
        }
        track(repository.save(id, form.toRequest()), saved -> {
            showMessage(UiMessage.text("Zapisano kod " + saved.code()));
            refresh();
        });
        return true;
    }

    public void moveToTrash(DiscountDto code) {
        track(repository.moveToTrash(code.id()), ignored -> {
            showMessage(UiMessage.text("Kod " + code.code() + " przeniesiono do kosza"));
            refresh();
        });
    }
}
