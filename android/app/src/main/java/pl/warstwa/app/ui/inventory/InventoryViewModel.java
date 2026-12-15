package pl.warstwa.app.ui.inventory;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialForm;
import pl.warstwa.app.domain.ProductForm;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Lista wybranego magazynu (produkcyjnego albo sprzedażowego) i operacje na pozycjach. */
public final class InventoryViewModel extends BaseViewModel {

    private final InventoryRepository repository;
    private final MutableLiveData<Warehouse> warehouse = new MutableLiveData<>(Warehouse.PRODUCTION);
    private final LiveData<List<InventoryItem>> materials;
    private final LiveData<List<InventoryItem>> products;
    private final MediatorLiveData<List<InventoryItem>> items = new MediatorLiveData<>();

    public InventoryViewModel(InventoryRepository repository) {
        this.repository = repository;
        this.materials = repository.observeMaterials();
        this.products = repository.observeProducts();
        items.addSource(materials, ignored -> publish());
        items.addSource(products, ignored -> publish());
        items.addSource(warehouse, ignored -> publish());
    }

    public LiveData<List<InventoryItem>> items() {
        return items;
    }

    public LiveData<Warehouse> warehouse() {
        return warehouse;
    }

    public void selectWarehouse(Warehouse selected) {
        if (selected != warehouse.getValue()) {
            warehouse.setValue(selected);
            refresh();
        }
    }

    public void refresh() {
        track(repository.refresh(currentWarehouse()), ignored -> { });
    }

    public void saveMaterial(Long id, MaterialForm form) {
        track(repository.saveMaterial(id, form.toRequest()), ignored -> showMessage(UiMessage.text("Zapisano")));
    }

    public void saveProduct(Long id, ProductForm form) {
        track(repository.saveProduct(id, form.toRequest()), ignored -> showMessage(UiMessage.text("Zapisano")));
    }

    public void restock(InventoryItem item, BigDecimal amount) {
        track(repository.restock(item, amount),
                ignored -> showMessage(UiMessage.text("Przyjęto na stan: " + item.getName())));
    }

    public void moveToTrash(InventoryItem item) {
        track(repository.moveToTrash(item),
                ignored -> showMessage(UiMessage.text("Przeniesiono do kosza: " + item.getName())));
    }

    private Warehouse currentWarehouse() {
        Warehouse current = warehouse.getValue();
        return current == null ? Warehouse.PRODUCTION : current;
    }

    private void publish() {
        List<InventoryItem> source = currentWarehouse() == Warehouse.SALES ? products.getValue() : materials.getValue();
        items.setValue(source == null ? Collections.emptyList() : source);
    }
}
