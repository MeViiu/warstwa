package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import java.util.List;
import java.util.Map;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.data.remote.dto.DiscountRequest;
import pl.warstwa.app.data.remote.dto.MaterialRequest;
import pl.warstwa.app.data.remote.dto.PricingDto;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.remote.dto.PrinterStatusDto;
import pl.warstwa.app.data.remote.dto.ProductRequest;
import pl.warstwa.app.data.remote.dto.ProductionRunDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.repository.DiscountRepository;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.data.repository.PrintJobRepository;
import pl.warstwa.app.data.repository.PrinterRepository;
import pl.warstwa.app.data.repository.ProductionRepository;
import pl.warstwa.app.domain.DiscountForm;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialForm;
import pl.warstwa.app.domain.PricingForm;
import pl.warstwa.app.domain.ProductForm;
import pl.warstwa.app.domain.RefundForm;
import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.discounts.DiscountsViewModel;
import pl.warstwa.app.ui.inventory.InventoryViewModel;
import pl.warstwa.app.ui.printers.PrintersViewModel;
import pl.warstwa.app.ui.printjobs.PricingViewModel;
import pl.warstwa.app.ui.printjobs.PrintJobsViewModel;
import pl.warstwa.app.ui.production.ProductionViewModel;
import pl.warstwa.app.ui.trash.TrashViewModel;

/** ViewModele rabatów, kosza, produkcji, drukarek, cennika, zwrotów i magazynu z atrapami repozytoriów. */
public class MoreViewModelsTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private static <T> LiveData<Resource<T>> ok(T value) {
        return new MutableLiveData<>(Resource.success(value));
    }

    private static <T> LiveData<Resource<T>> failed(String message) {
        return new MutableLiveData<>(Resource.error(message));
    }

    private static String message(pl.warstwa.app.ui.common.BaseViewModel viewModel) {
        return latest(viewModel.messages()).getContentIfNotHandled().resolve(null);
    }

    private static DiscountDto code(String code) {
        return new DiscountDto(3, code, null, "PERCENT", BigDecimal.TEN, "ALL", null, null, 0, null, null, true);
    }

    @Test
    public void discountsAreValidatedSavedAndTrashed() {
        DiscountRepository repository = mock(DiscountRepository.class);
        when(repository.codes()).thenReturn(ok(Collections.singletonList(code("WIOSNA"))));
        when(repository.save(any(), any(DiscountRequest.class))).thenReturn(ok(code("LATO")));
        when(repository.moveToTrash(3)).thenReturn(ok(null));
        DiscountsViewModel viewModel = new DiscountsViewModel(repository);

        assertTrue(latest(viewModel.codes()).isEmpty());
        viewModel.refresh();
        assertEquals("WIOSNA", latest(viewModel.codes()).get(0).code());

        DiscountForm invalid = new DiscountForm("", null, 0, "10", 0, null, null, null, null, true);
        assertFalse(viewModel.save(null, invalid));
        verify(repository, never()).save(any(), any());

        DiscountForm valid = new DiscountForm("lato", null, 0, "10", 0, null, null, null, null, true);
        assertTrue(viewModel.save(null, valid));
        assertEquals("Zapisano kod LATO", message(viewModel));
        verify(repository, times(2)).codes();

        viewModel.moveToTrash(code("WIOSNA"));
        assertEquals("Kod WIOSNA przeniesiono do kosza", message(viewModel));
        verify(repository, times(3)).codes();
    }

    @Test
    public void trashSwitchesWarehouseRestoresAndDeletes() {
        InventoryRepository repository = mock(InventoryRepository.class);
        TrashEntry entry = new TrashEntry(5, "PLA złoty", "2026-11-13T10:00:00Z", Warehouse.PRODUCTION);
        when(repository.trash(Warehouse.PRODUCTION)).thenReturn(ok(Collections.singletonList(entry)));
        when(repository.trash(Warehouse.SALES)).thenReturn(ok(Collections.emptyList()));
        when(repository.restore(entry)).thenReturn(ok(null));
        when(repository.deletePermanently(entry)).thenReturn(ok(null));
        TrashViewModel viewModel = new TrashViewModel(repository);

        viewModel.load();
        assertEquals(1, latest(viewModel.entries()).size());
        viewModel.select(Warehouse.SALES);
        assertTrue(latest(viewModel.entries()).isEmpty());
        viewModel.select(Warehouse.PRODUCTION);

        viewModel.restore(entry);
        assertEquals("Przywrócono: PLA złoty", message(viewModel));
        viewModel.deletePermanently(entry);
        assertEquals("Usunięto trwale: PLA złoty", message(viewModel));
        verify(repository, times(4)).trash(Warehouse.PRODUCTION);
    }

    @Test
    public void productionRunsAndReportsErrors() {
        ProductionRepository repository = mock(ProductionRepository.class);
        MutableLiveData<List<RecipeWithItems>> recipes = new MutableLiveData<>(Collections.emptyList());
        when(repository.observeRecipes()).thenReturn(recipes);
        when(repository.refresh()).thenReturn(ok(null));
        when(repository.produce(4, 3)).thenReturn(ok(new ProductionRunDto(1, 3)));
        when(repository.produce(4, 99)).thenReturn(failed("Brakuje materiału"));
        ProductionViewModel viewModel = new ProductionViewModel(repository);

        assertSame(recipes, viewModel.recipes());
        viewModel.produce(4, 3);
        assertNotNull(latest(viewModel.messages()).getContentIfNotHandled());
        verify(repository).refresh();
        viewModel.produce(4, 99);
        assertEquals("Brakuje materiału", message(viewModel));
        verify(repository).refresh();
        assertFalse(latest(viewModel.busy()));
    }

    @Test
    public void printersAreRefreshed() {
        PrinterRepository repository = mock(PrinterRepository.class);
        PrinterStatusDto status = new PrinterStatusDto(new PrinterStatusDto.Printer(1, "P-01", "P1S"), "IDLE", null, 0, 0,
                0, 0, 25, 25, Collections.emptyList());
        when(repository.statuses()).thenReturn(ok(Collections.singletonList(status)));
        PrintersViewModel viewModel = new PrintersViewModel(repository);

        assertTrue(latest(viewModel.printers()).isEmpty());
        viewModel.refresh();
        assertEquals("P-01", latest(viewModel.printers()).get(0).printer().name());
    }

    private static PricingDto pricing(String minimum) {
        Map<String, BigDecimal> perKg = new HashMap<>();
        perKg.put("PLA", new BigDecimal("90"));
        Map<String, BigDecimal> shipping = new HashMap<>();
        shipping.put("PARCEL_LOCKER", new BigDecimal("14.99"));
        shipping.put("COURIER", new BigDecimal("19.99"));
        shipping.put("PICKUP", BigDecimal.ZERO);
        return new PricingDto(perKg, new BigDecimal("1.10"), 150, new BigDecimal("2.50"), new BigDecimal("60"), 15,
                new BigDecimal("35"), new BigDecimal(minimum), new BigDecimal("12"), new BigDecimal("10"), 256, 256, 256,
                shipping, new BigDecimal("200"), 3);
    }

    @Test
    public void pricingLoadsAndSaves() {
        PrintJobRepository repository = mock(PrintJobRepository.class);
        when(repository.pricing()).thenReturn(ok(pricing("25")));
        when(repository.savePricing(any(PricingDto.class))).thenReturn(ok(pricing("30")));
        PricingViewModel viewModel = new PricingViewModel(repository);

        viewModel.load();
        PricingForm loaded = latest(viewModel.form());
        assertNotNull(loaded);
        viewModel.save(loaded);

        assertEquals("Zapisano cennik. Nowe wyceny w sklepie liczą się już według niego.", message(viewModel));
        verify(repository).savePricing(any(PricingDto.class));
        assertNotNull(latest(viewModel.form()));
    }

    @Test
    public void printRefundIsValidatedThenSent() {
        PrintJobRepository repository = mock(PrintJobRepository.class);
        PrintRequestDto request = new PrintRequestDto(4, "D-4", "ACCEPTED", null, "Anna", "a@example.com", null,
                "PICKUP", null, null, null, "a.stl", BigDecimal.ONE, 1, 1, 1, 12, "PLA", "STANDARD", 20, 1, null, 100, 1,
                null, BigDecimal.ZERO, BigDecimal.TEN, BigDecimal.TEN, null, null, "2026-11-13T10:00:00Z", null, null,
                "PL", null, null, 0, null);
        when(repository.refund(any(Long.class), any())).thenReturn(ok(new RefundDto(1, new BigDecimal("5"), "x",
                "ONLINE", false, "k", null)));
        when(repository.requests()).thenReturn(ok(Collections.singletonList(request)));
        PrintJobsViewModel viewModel = new PrintJobsViewModel(repository);

        assertFalse(viewModel.refund(request, new RefundForm("", "Pęknięty", false, BigDecimal.TEN)));
        verify(repository, never()).refund(any(Long.class), any());
        assertTrue(viewModel.refund(request, new RefundForm("5", "Pęknięty", false, BigDecimal.TEN)));
        assertEquals("D-4: zwrócono 5,00 zł", message(viewModel));
        assertEquals(1, latest(viewModel.requests()).size());

        viewModel.plateThumbnail(request, 2, bitmap -> { });
        verify(repository).plateThumbnail(any(Long.class), any(Integer.class), any());
    }

    @Test
    public void inventorySwitchesWarehousesAndSavesChanges() {
        InventoryRepository repository = mock(InventoryRepository.class);
        InventoryItem material = mock(InventoryItem.class);
        InventoryItem product = mock(InventoryItem.class);
        when(product.getName()).thenReturn("Brelok");
        MutableLiveData<List<InventoryItem>> materials = new MutableLiveData<>(Collections.singletonList(material));
        MutableLiveData<List<InventoryItem>> products = new MutableLiveData<>(Collections.singletonList(product));
        when(repository.observeMaterials()).thenReturn(materials);
        when(repository.observeProducts()).thenReturn(products);
        when(repository.refresh(any())).thenReturn(ok(null));
        when(repository.saveMaterial(any(), any())).thenReturn(ok(null));
        when(repository.saveProduct(any(), any())).thenReturn(ok(null));
        when(repository.restock(any(), any())).thenReturn(ok(null));
        when(repository.moveToTrash(any())).thenReturn(ok(null));
        InventoryViewModel viewModel = new InventoryViewModel(repository);

        assertSame(material, latest(viewModel.items()).get(0));
        viewModel.selectWarehouse(Warehouse.SALES);
        assertSame(product, latest(viewModel.items()).get(0));
        assertEquals(Warehouse.SALES, latest(viewModel.warehouse()));
        verify(repository).refresh(Warehouse.SALES);
        viewModel.selectWarehouse(Warehouse.SALES);
        verify(repository).refresh(Warehouse.SALES);
        products.setValue(null);
        assertTrue(latest(viewModel.items()).isEmpty());

        MaterialForm materialForm = mock(MaterialForm.class);
        when(materialForm.toRequest()).thenReturn(mock(MaterialRequest.class));
        viewModel.saveMaterial(null, materialForm);
        assertEquals("Zapisano", message(viewModel));
        ProductForm productForm = mock(ProductForm.class);
        when(productForm.toRequest()).thenReturn(mock(ProductRequest.class));
        viewModel.saveProduct(1L, productForm);
        assertEquals("Zapisano", message(viewModel));
        viewModel.restock(product, BigDecimal.TEN);
        assertEquals("Przyjęto na stan: Brelok", message(viewModel));
        viewModel.moveToTrash(product);
        assertEquals("Przeniesiono do kosza: Brelok", message(viewModel));
    }
}
