package pl.warstwa.app.ui.employees;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.repository.EmployeeRepository;
import pl.warstwa.app.domain.EmployeeForm;
import pl.warstwa.app.ui.common.BaseViewModel;

public final class EmployeesViewModel extends BaseViewModel {

    private final EmployeeRepository repository;
    private final MutableLiveData<List<EmployeeDto>> employees = new MutableLiveData<>(Collections.emptyList());

    public EmployeesViewModel(EmployeeRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<EmployeeDto>> employees() {
        return employees;
    }

    public void refresh() {
        track(repository.employees(), employees::setValue);
    }

    /** {@code id} == null tworzy nowe konto. */
    public void save(Long id, EmployeeForm form) {
        track(repository.save(id, form.toRequest()), saved -> {
            showMessage(UiMessage.text("Zapisano konto: " + saved.username()));
            refresh();
        });
    }
}
