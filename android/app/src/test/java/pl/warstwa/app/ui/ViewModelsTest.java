package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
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
import java.util.List;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.ProductItem;
import pl.warstwa.app.domain.ProductListing;
import pl.warstwa.app.domain.ProductPersonalization;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.login.LoginViewModel;

/** ViewModele testowane bez Androida: repozytoria są atrapami, a LiveData działa synchronicznie. */
public class ViewModelsTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    @Test
    public void loginWithEmptyFieldsShowsMessageWithoutCallingServer() {
        AuthRepository repository = mock(AuthRepository.class);
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login(" ", "");

        Event<UiMessage> event = latest(viewModel.messages());
        assertNotNull(event);
        assertNotNull(event.getContentIfNotHandled());
        verify(repository, never()).login(anyString(), anyString());
    }

    @Test
    public void successfulLoginEmitsNavigationEvent() {
        AuthRepository repository = mock(AuthRepository.class);
        MutableLiveData<Resource<LoginResponse>> response = new MutableLiveData<>(Resource.loading());
        when(repository.login("anna", "haslo")).thenReturn(response);
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login(" anna ", "haslo");
        assertTrue(latest(viewModel.busy()));
        response.setValue(Resource.success(new LoginResponse("jwt", "2026-11-03T20:00:00Z", "anna", "Anna", "SALES")));

        assertFalse(latest(viewModel.busy()));
        assertEquals(Boolean.TRUE, latest(viewModel.loggedIn()).getContentIfNotHandled());
    }

    @Test
    public void failedLoginShowsServerMessage() {
        AuthRepository repository = mock(AuthRepository.class);
        when(repository.login("anna", "zle")).thenReturn(new MutableLiveData<>(Resource.error("Nieprawidłowy login lub hasło")));
        LoginViewModel viewModel = new LoginViewModel(repository);

        viewModel.login("anna", "zle");

        assertEquals("Nieprawidłowy login lub hasło",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertNull(latest(viewModel.loggedIn()));
    }

    @Test
    public void inventoryShowsSelectedWarehouse() {
        InventoryRepository repository = mock(InventoryRepository.class);
        InventoryItem material = new MaterialItem(1, MaterialItem.KIND_ACCESSORY, "Magnes", BigDecimal.TEN,
                BigDecimal.ONE, "szt.", false, null, null, null, null);
        InventoryItem product = new ProductItem(2, "BRL", "Brelok", null, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE, false, "IN_STOCK", null,
                ProductListing.defaults(), ProductPersonalization.NONE, Collections.emptyList());
        when(repository.observeMaterials()).thenReturn(new MutableLiveData<>(Collections.singletonList(material)));
        when(repository.observeProducts()).thenReturn(new MutableLiveData<>(Collections.singletonList(product)));
        when(repository.refresh(Warehouse.SALES)).thenReturn(new MutableLiveData<>(Resource.success(null)));
        InventoryViewModel viewModel = new InventoryViewModel(repository);

        List<InventoryItem> productionItems = latest(viewModel.items());
        assertEquals("Magnes", productionItems.get(0).getName());

        viewModel.selectWarehouse(Warehouse.SALES);

        assertEquals("Brelok", latest(viewModel.items()).get(0).getName());
        verify(repository).refresh(Warehouse.SALES);
    }

    @Test
    public void inventoryErrorIsShownButCachedListStays() {
        InventoryRepository repository = mock(InventoryRepository.class);
        InventoryItem material = new MaterialItem(1, MaterialItem.KIND_ACCESSORY, "Magnes", BigDecimal.TEN,
                BigDecimal.ONE, "szt.", false, null, null, null, null);
        when(repository.observeMaterials()).thenReturn(new MutableLiveData<>(Collections.singletonList(material)));
        when(repository.observeProducts()).thenReturn(new MutableLiveData<>(Collections.emptyList()));
        when(repository.refresh(Warehouse.PRODUCTION))
                .thenReturn(new MutableLiveData<>(Resource.error("Brak połączenia z serwerem. Sprawdź sieć lub VPN.")));
        InventoryViewModel viewModel = new InventoryViewModel(repository);

        viewModel.refresh();

        assertEquals(1, latest(viewModel.items()).size());
        assertEquals("Brak połączenia z serwerem. Sprawdź sieć lub VPN.",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }
}
