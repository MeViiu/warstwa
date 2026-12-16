package pl.warstwa.app.ui.emails;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import pl.warstwa.app.data.remote.dto.EmailDto;
import pl.warstwa.app.data.repository.EmailRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class EmailsViewModel extends BaseViewModel {

    private final EmailRepository repository;
    private final MutableLiveData<List<EmailDto>> emails = new MutableLiveData<>(Collections.emptyList());

    public EmailsViewModel(EmailRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<EmailDto>> emails() {
        return emails;
    }

    public void refresh() {
        track(repository.recent(), emails::setValue);
    }
}
