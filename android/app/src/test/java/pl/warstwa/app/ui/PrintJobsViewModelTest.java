package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.PricingDto;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.repository.PrintJobRepository;
import pl.warstwa.app.domain.PricingForm;
import pl.warstwa.app.domain.PrintJobStatus;
import pl.warstwa.app.ui.printjobs.PricingViewModel;
import pl.warstwa.app.ui.printjobs.PrintJobsViewModel;

public class PrintJobsViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final PrintJobRepository repository = mock(PrintJobRepository.class);

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private static PrintRequestDto request(String status) {
        return new PrintRequestDto(4, "D-2611-0004", status, null, "Anna", "anna@example.com", null, "PICKUP", null, null,
                null, "smok.stl", BigDecimal.TEN, 10, 10, 10, 12, "PLA", "STANDARD", 20, 1, null, 100, 1, null, BigDecimal.ZERO,
                new BigDecimal("25"), null, null, null, null, null, null, null, null, null, 0, null);
    }

    @Test
    public void acceptingRefreshesListAndConfirms() {
        when(repository.requests()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(request("ACCEPTED")))));
        when(repository.changeStatus(4, PrintJobStatus.ACCEPTED, "Jutro"))
                .thenReturn(new MutableLiveData<>(Resource.success(request("ACCEPTED"))));
        PrintJobsViewModel viewModel = new PrintJobsViewModel(repository);

        viewModel.changeStatus(request("NEW"), PrintJobStatus.ACCEPTED, "Jutro");

        assertEquals("D-2611-0004: Potwierdzone", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals("ACCEPTED", latest(viewModel.requests()).get(0).status());
    }

    @Test
    public void rejectionWithoutReasonIsStoppedBeforeServer() {
        PrintJobsViewModel viewModel = new PrintJobsViewModel(repository);

        viewModel.changeStatus(request("NEW"), PrintJobStatus.REJECTED, "  ");

        assertEquals("Podaj klientowi powód odrzucenia", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(repository, never()).changeStatus(anyLong(), any(), any());
    }

    @Test
    public void invalidPricingIsNotSent() {
        PricingViewModel viewModel = new PricingViewModel(repository);
        Map<String, String> empty = new HashMap<>();

        viewModel.save(new PricingForm(empty));

        assertEquals("Uzupełnij pole: Cena prądu (zł za kWh)",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(repository, never()).savePricing(any(PricingDto.class));
    }
}
