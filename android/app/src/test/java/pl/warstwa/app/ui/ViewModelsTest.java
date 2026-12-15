package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Rule;
import org.junit.Test;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.Resource;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.remote.dto.LoginResponse;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.ProductionRunDto;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.data.repository.AuthRepository;
import pl.warstwa.app.data.repository.DashboardRepository;
import pl.warstwa.app.data.repository.DiscountRepository;
import pl.warstwa.app.data.repository.EmployeeRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.data.repository.ProductionRepository;
import pl.warstwa.app.data.repository.PurchasingRepository;
import pl.warstwa.app.data.repository.ReportRepository;
import pl.warstwa.app.domain.DiscountForm;
import pl.warstwa.app.domain.EmployeeForm;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.domain.ProductItem;
import pl.warstwa.app.domain.ProductListing;
import pl.warstwa.app.domain.ProductPersonalization;
import pl.warstwa.app.domain.PurchaseStatus;
import pl.warstwa.app.domain.ReportPeriod;
import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.dashboard.DashboardViewModel;
import pl.warstwa.app.ui.discounts.DiscountsViewModel;
import pl.warstwa.app.ui.employees.EmployeesViewModel;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.login.LoginViewModel;
import pl.warstwa.app.ui.orders.OrdersViewModel;
import pl.warstwa.app.ui.production.ProductionViewModel;
import pl.warstwa.app.ui.purchasing.PurchasingViewModel;
import pl.warstwa.app.ui.reports.ReportsViewModel;
import pl.warstwa.app.ui.trash.TrashViewModel;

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

    @Test
    public void dashboardRefreshPublishesData() {
        DashboardRepository repository = mock(DashboardRepository.class);
        DashboardDto dto = mock(DashboardDto.class);
        when(repository.dashboard()).thenReturn(new MutableLiveData<>(Resource.success(dto)));
        DashboardViewModel viewModel = new DashboardViewModel(repository);

        viewModel.refresh();

        assertEquals(dto, latest(viewModel.dashboard()));
    }

    @Test
    public void ordersFiltersActiveAndChangesStatus() {
        OrderRepository repository = mock(OrderRepository.class);
        OrderDto activeOrder = mock(OrderDto.class);
        when(activeOrder.id()).thenReturn(10L);
        when(activeOrder.number()).thenReturn("ZAM-10");
        when(activeOrder.orderStatus()).thenReturn(OrderStatus.PAID);

        OrderDto closedOrder = mock(OrderDto.class);
        when(closedOrder.orderStatus()).thenReturn(OrderStatus.CANCELLED);

        when(repository.orders()).thenReturn(new MutableLiveData<>(Resource.success(Arrays.asList(activeOrder, closedOrder))));
        when(repository.changeStatus(10L, OrderStatus.SHIPPED)).thenReturn(new MutableLiveData<>(Resource.success(activeOrder)));

        OrdersViewModel viewModel = new OrdersViewModel(repository);
        viewModel.refresh();

        assertEquals(1, latest(viewModel.orders()).size());
        assertEquals(10L, latest(viewModel.orders()).get(0).id());

        viewModel.showOnlyActive(false);
        assertEquals(2, latest(viewModel.orders()).size());

        viewModel.changeStatus(activeOrder, OrderStatus.SHIPPED);
        assertEquals("ZAM-10: " + OrderStatus.SHIPPED.label(),
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void discountsValidatesSavesAndMovesToTrash() {
        DiscountRepository repository = mock(DiscountRepository.class);
        DiscountDto savedDto = mock(DiscountDto.class);
        when(savedDto.id()).thenReturn(5L);
        when(savedDto.code()).thenReturn("LATO10");

        when(repository.codes()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(savedDto))));
        when(repository.save(eq(null), any())).thenReturn(new MutableLiveData<>(Resource.success(savedDto)));
        when(repository.moveToTrash(5L)).thenReturn(new MutableLiveData<>(Resource.success(null)));

        DiscountsViewModel viewModel = new DiscountsViewModel(repository);

        DiscountForm invalidForm = mock(DiscountForm.class);
        when(invalidForm.validate()).thenReturn(Optional.of("Kod jest wymagany"));
        assertFalse(viewModel.save(null, invalidForm));
        assertNotNull(latest(viewModel.messages()).getContentIfNotHandled());

        DiscountForm validForm = mock(DiscountForm.class);
        when(validForm.validate()).thenReturn(Optional.empty());
        assertTrue(viewModel.save(null, validForm));
        assertEquals("Zapisano kod LATO10", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals(1, latest(viewModel.codes()).size());

        viewModel.moveToTrash(savedDto);
        assertEquals("Kod LATO10 przeniesiono do kosza",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void trashSelectsWarehouseRestoresAndDeletesPermanently() {
        InventoryRepository repository = mock(InventoryRepository.class);
        TrashEntry entry = mock(TrashEntry.class);
        when(entry.name()).thenReturn("Filament PLA");

        when(repository.trash(Warehouse.SALES)).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(entry))));
        when(repository.restore(entry)).thenReturn(new MutableLiveData<>(Resource.success(null)));
        when(repository.deletePermanently(entry)).thenReturn(new MutableLiveData<>(Resource.success(null)));

        TrashViewModel viewModel = new TrashViewModel(repository);
        viewModel.select(Warehouse.SALES);
        assertEquals(1, latest(viewModel.entries()).size());

        viewModel.restore(entry);
        assertEquals("Przywrócono: Filament PLA",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));

        viewModel.deletePermanently(entry);
        assertEquals("Usunięto trwale: Filament PLA",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void purchasingRefreshesOrdersSuppliersAndChangesStatus() {
        PurchasingRepository repository = mock(PurchasingRepository.class);
        PurchaseOrderDto po = mock(PurchaseOrderDto.class);
        when(po.id()).thenReturn(3L);
        when(po.number()).thenReturn("ZAM-DOST-3");
        when(po.safeLines()).thenReturn(Collections.emptyList());

        SuggestionDto suggestion = mock(SuggestionDto.class);
        SupplierDto supplier = mock(SupplierDto.class);
        when(supplier.id()).thenReturn(7L);

        when(repository.orders()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(po))));
        when(repository.suggestions()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(suggestion))));
        when(repository.suppliers()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(supplier))));
        when(repository.createSupplier(any())).thenReturn(new MutableLiveData<>(Resource.success(supplier)));
        when(repository.createFromSuggestions(7L)).thenReturn(new MutableLiveData<>(Resource.success(po)));
        when(repository.changeStatus(3L, PurchaseStatus.ORDERED)).thenReturn(new MutableLiveData<>(Resource.success(po)));

        PurchasingViewModel viewModel = new PurchasingViewModel(repository);
        viewModel.refresh();
        assertEquals(1, latest(viewModel.orders()).size());
        assertEquals(1, latest(viewModel.suggestions()).size());

        List<SupplierDto> loadedSuppliers = new ArrayList<>();
        viewModel.loadSuppliers(loadedSuppliers::addAll);
        assertEquals(1, loadedSuppliers.size());

        viewModel.addSupplierAndOrderSuggestions(mock(SupplierRequest.class));
        assertEquals("Utworzono szkic ZAM-DOST-3 (0 poz.)",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));

        viewModel.changeStatus(po, PurchaseStatus.ORDERED);
        assertEquals("ZAM-DOST-3: " + PurchaseStatus.ORDERED.label(),
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }

    @Test
    public void employeesRefreshesAndSavesAccount() {
        EmployeeRepository repository = mock(EmployeeRepository.class);
        EmployeeDto dto = mock(EmployeeDto.class);
        when(dto.username()).thenReturn("janek");
        when(repository.employees()).thenReturn(new MutableLiveData<>(Resource.success(Collections.singletonList(dto))));
        when(repository.save(eq(null), any())).thenReturn(new MutableLiveData<>(Resource.success(dto)));

        EmployeesViewModel viewModel = new EmployeesViewModel(repository);
        viewModel.save(null, mock(EmployeeForm.class));

        assertEquals("Zapisano konto: janek",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals(1, latest(viewModel.employees()).size());
    }

    @Test
    public void productionObservesRecipesAndProducesUnits() {
        ProductionRepository repository = mock(ProductionRepository.class);
        RecipeWithItems recipe = mock(RecipeWithItems.class);
        ProductionRunDto run = mock(ProductionRunDto.class);
        when(run.units()).thenReturn(4);
        when(repository.observeRecipes()).thenReturn(new MutableLiveData<>(Collections.singletonList(recipe)));
        when(repository.refresh()).thenReturn(new MutableLiveData<>(Resource.success(null)));
        when(repository.produce(9L, 4)).thenReturn(new MutableLiveData<>(Resource.success(run)));

        ProductionViewModel viewModel = new ProductionViewModel(repository);
        assertEquals(1, latest(viewModel.recipes()).size());

        viewModel.produce(9L, 4);
        assertNotNull(latest(viewModel.messages()).getContentIfNotHandled());
        verify(repository).refresh();
    }

    @Test
    public void reportsSelectsPeriodRefreshesAndExportsCsv() {
        ReportRepository repository = mock(ReportRepository.class);
        SalesReportDto reportDto = mock(SalesReportDto.class);
        File csvFile = new File("raport.csv");
        ReportPeriod chosen = ReportPeriod.LAST_7_DAYS;

        when(repository.report(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new MutableLiveData<>(Resource.success(reportDto)));
        when(repository.exportCsv(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new MutableLiveData<>(Resource.success(csvFile)));

        ReportsViewModel viewModel = new ReportsViewModel(repository);
        viewModel.select(chosen);

        assertEquals(chosen, latest(viewModel.period()));
        assertEquals(reportDto, latest(viewModel.report()));

        viewModel.exportCsv();
        assertEquals(csvFile, latest(viewModel.exported()).getContentIfNotHandled());
    }
}