package pl.warstwa.app.ui.orders;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.ui.common.BaseViewModel;

/** Lista zamówień z filtrem „do realizacji / wszystkie” i zmianą statusu. */
public final class OrdersViewModel extends BaseViewModel {

    private final OrderRepository repository;
    private final MutableLiveData<List<OrderDto>> allOrders = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> onlyActive = new MutableLiveData<>(true);
    private final MediatorLiveData<List<OrderDto>> visibleOrders = new MediatorLiveData<>();

    public OrdersViewModel(OrderRepository repository) {
        this.repository = repository;
        visibleOrders.addSource(allOrders, ignored -> publish());
        visibleOrders.addSource(onlyActive, ignored -> publish());
    }

    public LiveData<List<OrderDto>> orders() {
        return visibleOrders;
    }

    public void showOnlyActive(boolean active) {
        onlyActive.setValue(active);
    }

    public void refresh() {
        track(repository.orders(), allOrders::setValue);
    }

    public void changeStatus(OrderDto order, OrderStatus next) {
        track(repository.changeStatus(order.id(), next), updated -> {
            showMessage(UiMessage.text(order.number() + ": " + next.label()));
            refresh();
        });
    }

    private void publish() {
        List<OrderDto> orders = allOrders.getValue() == null ? Collections.emptyList() : allOrders.getValue();
        boolean active = Boolean.TRUE.equals(onlyActive.getValue());
        visibleOrders.setValue(active
                ? orders.stream().filter(order -> order.orderStatus().isActive()).collect(Collectors.toList())
                : orders);
    }
}
