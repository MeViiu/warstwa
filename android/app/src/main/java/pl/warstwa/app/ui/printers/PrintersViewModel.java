package pl.warstwa.app.ui.printers;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import pl.warstwa.app.data.remote.dto.PrinterStatusDto;
import pl.warstwa.app.data.repository.PrinterRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class PrintersViewModel extends BaseViewModel {

    private final PrinterRepository repository;
    private final MutableLiveData<List<PrinterStatusDto>> printers = new MutableLiveData<>(Collections.emptyList());

    public PrintersViewModel(PrinterRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<PrinterStatusDto>> printers() {
        return printers;
    }

    public void refresh() {
        track(repository.statuses(), printers::setValue);
    }
}
