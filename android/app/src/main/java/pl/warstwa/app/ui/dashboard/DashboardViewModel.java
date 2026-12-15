package pl.warstwa.app.ui.dashboard;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.repository.DashboardRepository;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class DashboardViewModel extends BaseViewModel {

    private final DashboardRepository repository;
    private final MutableLiveData<DashboardDto> dashboard = new MutableLiveData<>();

    public DashboardViewModel(DashboardRepository repository) {
        this.repository = repository;
    }

    public LiveData<DashboardDto> dashboard() {
        return dashboard;
    }

    public void refresh() {
        track(repository.dashboard(), dashboard::setValue);
    }
}
