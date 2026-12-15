package pl.warstwa.app.ui.printjobs;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.repository.PrintJobRepository;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.PrintJobStatus;
import pl.warstwa.app.domain.RefundForm;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Lista zleceń druku z plików klientów i przestawianie ich etapów. */
public final class PrintJobsViewModel extends BaseViewModel {

    private final PrintJobRepository repository;

    /** Podgląd płyty z projektu klienta (do okna szczegółów zlecenia). */
    public void plateThumbnail(PrintRequestDto request, int plate, java.util.function.Consumer<android.graphics.Bitmap> onLoaded) {
        repository.plateThumbnail(request.id(), plate, onLoaded);
    }
    private final MutableLiveData<List<PrintRequestDto>> requests = new MutableLiveData<>(Collections.emptyList());

    public PrintJobsViewModel(PrintJobRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<PrintRequestDto>> requests() {
        return requests;
    }

    public void refresh() {
        track(repository.requests(), requests::setValue);
    }

    /** @return true, gdy formularz był poprawny i zwrot poszedł do serwera */
    public boolean refund(PrintRequestDto request, RefundForm form) {
        Optional<String> error = form.validate();
        if (error.isPresent()) {
            showMessage(UiMessage.text(error.get()));
            return false;
        }
        track(repository.refund(request.id(), form.toRequest()), refund -> {
            showMessage(UiMessage.text(request.number() + ": zwrócono " + Numbers.formatMoney(refund.amount()) + " zł"));
            refresh();
        });
        return true;
    }

    public void changeStatus(PrintRequestDto request, PrintJobStatus next, String note) {
        if (next.needsNote() && (note == null || note.trim().isEmpty())) {
            showMessage(UiMessage.text("Podaj klientowi powód odrzucenia"));
            return;
        }
        track(repository.changeStatus(request.id(), next, note), updated -> {
            showMessage(UiMessage.text(updated.number() + ": " + next.label()));
            refresh();
        });
    }
}
