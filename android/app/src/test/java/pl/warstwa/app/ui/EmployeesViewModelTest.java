package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.repository.EmployeeRepository;
import pl.warstwa.app.data.session.StaffRole;
import pl.warstwa.app.domain.EmployeeForm;
import pl.warstwa.app.ui.employees.EmployeesViewModel;

public class EmployeesViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final EmployeeRepository repository = mock(EmployeeRepository.class);

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    @Test
    public void savingNewAccountShowsMessageAndReloadsList() {
        EmployeeDto anna = new EmployeeDto(6, "anna.k", "Anna", "SALES", true);
        when(repository.save(isNull(), any())).thenReturn(new MutableLiveData<>(Resource.success(anna)));
        when(repository.employees()).thenReturn(new MutableLiveData<>(Resource.success(Arrays.asList(anna))));
        EmployeesViewModel viewModel = new EmployeesViewModel(repository);

        viewModel.save(null, new EmployeeForm(true, "anna.k", "Anna", StaffRole.SALES, true, "bezpieczne-haslo"));

        assertEquals("Zapisano konto: anna.k", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals(1, latest(viewModel.employees()).size());
    }

    @Test
    public void serverRuleIsShownToOwner() {
        when(repository.save(any(), any()))
                .thenReturn(new MutableLiveData<>(Resource.error("Musi zostać co najmniej jeden aktywny właściciel")));
        EmployeesViewModel viewModel = new EmployeesViewModel(repository);

        viewModel.save(1L, new EmployeeForm(false, "wlasciciel", "Szef", StaffRole.MANAGER, true, ""));

        assertEquals("Musi zostać co najmniej jeden aktywny właściciel",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals(Collections.emptyList(), latest(viewModel.employees()));
    }
}
