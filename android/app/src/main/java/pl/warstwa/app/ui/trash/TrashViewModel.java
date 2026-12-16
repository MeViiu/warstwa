package pl.warstwa.app.ui.trash;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.repository.InventoryRepository;
import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Kosz: przywracanie (cofnięcie soft delete) i trwałe usuwanie (hard delete). */
public final class TrashViewModel extends BaseViewModel {

    private final InventoryRepository repository;
    private final MutableLiveData<List<TrashEntry>> entries = new MutableLiveData<>(Collections.emptyList());
    private Warehouse warehouse = Warehouse.PRODUCTION;

    public TrashViewModel(InventoryRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<TrashEntry>> entries() {
        return entries;
    }

    public void select(Warehouse selected) {
        warehouse = selected;
        load();
    }

    public void load() {
        track(repository.trash(warehouse), entries::setValue);
    }

    public void restore(TrashEntry entry) {
        track(repository.restore(entry), ignored -> {
            showMessage(UiMessage.text("Przywrócono: " + entry.name()));
            load();
        });
    }

    public void deletePermanently(TrashEntry entry) {
        track(repository.deletePermanently(entry), ignored -> {
            showMessage(UiMessage.text("Usunięto trwale: " + entry.name()));
            load();
        });
    }
}
