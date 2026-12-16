package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.data.repository.DashboardRepository;
import pl.warstwa.app.data.repository.PurchasingRepository;
import pl.warstwa.app.domain.PurchaseStatus;
import pl.warstwa.app.ui.dashboard.DashboardViewModel;
import pl.warstwa.app.ui.purchasing.PurchasingViewModel;

public class PurchasingAndDashboardViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final PurchasingRepository purchasing = mock(PurchasingRepository.class);

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private static PurchaseOrderDto order(String status) {
        return new PurchaseOrderDto(5, "Z-2611-0005", "Hurtownia", status,
                Collections.singletonList(new PurchaseOrderDto.Line("PLA złoty", new BigDecimal("552"), "g", null,
                        new BigDecimal("48"))), null, null, null);
    }

    private void stubLists() {
        when(purchasing.orders()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(order("DRAFT")))));
        when(purchasing.suggestions()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(
                new SuggestionDto(2, "PLA złoty", "g", new BigDecimal("48"), new BigDecimal("300"), new BigDecimal("552"))))));
    }

    @Test
    public void refreshLoadsOrdersAndSuggestions() {
        stubLists();
        PurchasingViewModel viewModel = new PurchasingViewModel(purchasing);

        viewModel.refresh();

        assertEquals("Z-2611-0005", latest(viewModel.orders()).get(0).number());
        assertEquals(new BigDecimal("552"), latest(viewModel.suggestions()).get(0).suggestedQuantity());
    }

    @Test
    public void newSupplierGetsDraftWithSuggestions() {
        stubLists();
        when(purchasing.createSupplier(any())).thenReturn(new MutableLiveData<>(Resource.success(
                new SupplierDto(9, "Nowa hurtownia", null, null, null))));
        when(purchasing.createFromSuggestions(9)).thenReturn(new MutableLiveData<>(Resource.success(order("DRAFT"))));
        PurchasingViewModel viewModel = new PurchasingViewModel(purchasing);

        viewModel.addSupplierAndOrderSuggestions(new SupplierRequest("Nowa hurtownia", null, null, null));

        verify(purchasing).createFromSuggestions(9);
        assertEquals("Utworzono szkic Z-2611-0005 (1 poz.)", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void receivingDeliveryRefreshesLists() {
        stubLists();
        when(purchasing.changeStatus(5, PurchaseStatus.RECEIVED))
                .thenReturn(new MutableLiveData<>(Resource.success(order("RECEIVED"))));
        PurchasingViewModel viewModel = new PurchasingViewModel(purchasing);

        viewModel.changeStatus(order("ORDERED"), PurchaseStatus.RECEIVED);

        assertEquals("Z-2611-0005: Dostawa przyjęta", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(purchasing, times(1)).orders();
        verify(purchasing, times(1)).suggestions();
    }

    @Test
    public void suppliersAreHandedToTheScreen() {
        List<SupplierDto> suppliers = Collections.singletonList(new SupplierDto(1, "Hurtownia", null, null, null));
        when(purchasing.suppliers()).thenReturn(new MutableLiveData<>(Resource.success(suppliers)));
        PurchasingViewModel viewModel = new PurchasingViewModel(purchasing);
        List<SupplierDto> received = new ArrayList<>();

        viewModel.loadSuppliers(received::addAll);

        assertEquals("Hurtownia", received.get(0).name());
    }

    @Test
    public void dashboardShowsServerData() {
        DashboardRepository repository = mock(DashboardRepository.class);
        DashboardDto data = new DashboardDto(new BigDecimal("93"), 2L, 2, 3, 1L,
                Collections.singletonList(new DashboardDto.Alert("CRITICAL", "PRINTER_ERROR", "Drukarka P-02: błąd wydruku")));
        when(repository.dashboard()).thenReturn(new MutableLiveData<>(Resource.success(data)));
        DashboardViewModel viewModel = new DashboardViewModel(repository);

        viewModel.refresh();

        assertEquals("Drukarka P-02: błąd wydruku", latest(viewModel.dashboard()).safeAlerts().get(0).message());
    }
}
