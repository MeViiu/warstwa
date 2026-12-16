package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.ui.orders.OrdersViewModel;

public class OrdersViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private static OrderDto order(long id, String status) {
        return new OrderDto(id, "W-" + id, "Klient", "k@example.com", status, Collections.emptyList(),
                BigDecimal.TEN, null, null, null, null, null);
    }

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    private final OrderRepository repository = mock(OrderRepository.class);
    private final List<OrderDto> orders = Arrays.asList(order(3, "NEW"), order(2, "SHIPPED"), order(1, "CANCELLED"));

    @Test
    public void showsOnlyOrdersToHandleByDefault() {
        when(repository.orders()).thenReturn(new MutableLiveData<>(Resource.success(orders)));
        OrdersViewModel viewModel = new OrdersViewModel(repository);

        viewModel.refresh();

        assertEquals(1, latest(viewModel.orders()).size());
        assertEquals("W-3", latest(viewModel.orders()).get(0).number());

        viewModel.showOnlyActive(false);

        assertEquals(3, latest(viewModel.orders()).size());
    }

    @Test
    public void changingStatusShowsMessageAndReloads() {
        when(repository.orders()).thenReturn(new MutableLiveData<>(Resource.success(orders)));
        when(repository.changeStatus(3, OrderStatus.PAID))
                .thenReturn(new MutableLiveData<>(Resource.success(order(3, "PAID"))));
        OrdersViewModel viewModel = new OrdersViewModel(repository);

        viewModel.changeStatus(order(3, "NEW"), OrderStatus.PAID);

        assertEquals("W-3: Opłacone", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(repository, times(1)).orders();
    }

    @Test
    public void rejectedChangeShowsServerMessage() {
        when(repository.changeStatus(2, OrderStatus.PAID))
                .thenReturn(new MutableLiveData<>(Resource.error("Nie można zmienić statusu z SHIPPED na PAID")));
        OrdersViewModel viewModel = new OrdersViewModel(repository);

        viewModel.changeStatus(order(2, "SHIPPED"), OrderStatus.PAID);

        assertEquals("Nie można zmienić statusu z SHIPPED na PAID",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
    }
}
