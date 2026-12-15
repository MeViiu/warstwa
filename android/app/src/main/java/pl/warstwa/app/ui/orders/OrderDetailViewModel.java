package pl.warstwa.app.ui.orders;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.domain.RefundForm;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Szczegóły jednego zamówienia: dane klienta, pozycje, historia i zmiana statusu. */
public final class OrderDetailViewModel extends BaseViewModel {

    private final OrderRepository repository;
    private final MutableLiveData<OrderDto> order = new MutableLiveData<>();
    private final MutableLiveData<List<RefundDto>> refunds = new MutableLiveData<>(Collections.emptyList());
    private long orderId;

    public OrderDetailViewModel(OrderRepository repository) {
        this.repository = repository;
    }

    public LiveData<OrderDto> order() {
        return order;
    }

    public LiveData<List<RefundDto>> refunds() {
        return refunds;
    }

    public void load(long id) {
        orderId = id;
        track(repository.order(id), order::setValue);
        track(repository.refunds(id), refunds::setValue);
    }

    /** @return true, gdy formularz był poprawny i zwrot poszedł do serwera */
    public boolean refund(RefundForm form) {
        Optional<String> error = form.validate();
        if (error.isPresent()) {
            showMessage(UiMessage.text(error.get()));
            return false;
        }
        track(repository.refund(orderId, form.toRequest()), refund -> {
            showMessage(UiMessage.text("Zwrócono " + Numbers.formatMoney(refund.amount()) + " zł"
                    + (refund.cancelled() ? ", zamówienie anulowane" : "")));
            load(orderId);
        });
        return true;
    }

    public void changeStatus(OrderStatus next) {
        track(repository.changeStatus(orderId, next), updated -> {
            showMessage(UiMessage.text(updated.number() + ": " + next.label()));
            load(orderId);
        });
    }
}
