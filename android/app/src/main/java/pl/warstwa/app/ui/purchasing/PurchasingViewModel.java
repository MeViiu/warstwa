package pl.warstwa.app.ui.purchasing;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.data.repository.PurchasingRepository;
import pl.warstwa.app.domain.PurchaseStatus;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Dostawy: co domówić, zamówienia u dostawców i ich kolejne etapy aż do przyjęcia na stan. */
public final class PurchasingViewModel extends BaseViewModel {

    private final PurchasingRepository repository;
    private final MutableLiveData<List<PurchaseOrderDto>> orders = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<SuggestionDto>> suggestions = new MutableLiveData<>(Collections.emptyList());

    public PurchasingViewModel(PurchasingRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<PurchaseOrderDto>> orders() {
        return orders;
    }

    public LiveData<List<SuggestionDto>> suggestions() {
        return suggestions;
    }

    public void refresh() {
        track(repository.orders(), orders::setValue);
        track(repository.suggestions(), suggestions::setValue);
    }

    /** Pobiera dostawców, żeby ekran mógł zapytać, u kogo zamówić braki. */
    public void loadSuppliers(Consumer<List<SupplierDto>> onLoaded) {
        track(repository.suppliers(), onLoaded);
    }

    public void orderSuggestionsFrom(long supplierId) {
        track(repository.createFromSuggestions(supplierId), created -> {
            showMessage(UiMessage.text("Utworzono szkic " + created.number() + " (" + created.safeLines().size() + " poz.)"));
            refresh();
        });
    }

    /** Nowy dostawca i od razu szkic zamówienia braków u niego. */
    public void addSupplierAndOrderSuggestions(SupplierRequest request) {
        track(repository.createSupplier(request), supplier -> orderSuggestionsFrom(supplier.id()));
    }

    public void changeStatus(PurchaseOrderDto order, PurchaseStatus next) {
        track(repository.changeStatus(order.id(), next), updated -> {
            showMessage(UiMessage.text(updated.number() + ": " + next.label()));
            refresh();
        });
    }
}
