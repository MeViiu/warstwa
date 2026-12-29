package pl.warstwa.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.remote.dto.RefundRequest;
import pl.warstwa.app.data.repository.OrderRepository;
import pl.warstwa.app.domain.OrderStatus;
import pl.warstwa.app.domain.RefundForm;
import pl.warstwa.app.ui.orders.OrderDetailViewModel;

public class OrderDetailViewModelTest {

    @Rule
    public final InstantTaskExecutorRule instantExecutor = new InstantTaskExecutorRule();

    private final OrderRepository repository = mock(OrderRepository.class);

    private static OrderDto order(String status) {
        return new OrderDto(7, "W-2611-0007", "Anna", "anna@example.com", status, Collections.emptyList(),
                BigDecimal.TEN, null, null, null, null, Collections.emptyList());
    }

    private static <T> T latest(LiveData<T> liveData) {
        liveData.observeForever(value -> { });
        return liveData.getValue();
    }

    @Before
    public void noRefundsYet() {
        when(repository.refunds(anyLong())).thenReturn(new MutableLiveData<>(Resource.success(Collections.emptyList())));
    }

    @Test
    public void loadsOrderDetails() {
        when(repository.order(7)).thenReturn(new MutableLiveData<>(Resource.success(order("NEW"))));
        OrderDetailViewModel viewModel = new OrderDetailViewModel(repository);

        viewModel.load(7);

        assertEquals("anna@example.com", latest(viewModel.order()).customerEmail());
        assertTrue(latest(viewModel.refunds()).isEmpty());
    }

    @Test
    public void statusChangeReloadsDetailsWithNewHistory() {
        when(repository.order(7))
                .thenReturn(new MutableLiveData<>(Resource.success(order("NEW"))))
                .thenReturn(new MutableLiveData<>(Resource.success(order("PAID"))));
        when(repository.changeStatus(7, OrderStatus.PAID))
                .thenReturn(new MutableLiveData<>(Resource.success(order("PAID"))));
        OrderDetailViewModel viewModel = new OrderDetailViewModel(repository);
        viewModel.load(7);

        viewModel.changeStatus(OrderStatus.PAID);

        assertEquals(OrderStatus.PAID, latest(viewModel.order()).orderStatus());
        assertEquals("W-2611-0007: Opłacone", latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(repository, times(2)).order(7);
    }

    @Test
    public void refundIsSentAndDetailsWithRefundListAreReloaded() {
        RefundDto refund = new RefundDto(1, new BigDecimal("4.50"), "Rysa", "ONLINE", true, "kierownik",
                "2026-11-06T10:00:00Z");
        when(repository.order(7)).thenReturn(new MutableLiveData<>(Resource.success(order("PAID"))));
        when(repository.refunds(7)).thenReturn(new MutableLiveData<>(Resource.success(Collections.emptyList())))
                .thenReturn(new MutableLiveData<>(Resource.success(List.of(refund))));
        when(repository.refund(7, new RefundRequest(new BigDecimal("4.50"), "Rysa", true)))
                .thenReturn(new MutableLiveData<>(Resource.success(refund)));
        OrderDetailViewModel viewModel = new OrderDetailViewModel(repository);
        viewModel.load(7);

        assertTrue(viewModel.refund(new RefundForm("4,50", " Rysa ", true, BigDecimal.TEN)));

        assertEquals("Zwrócono 4,50 zł, zamówienie anulowane",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        assertEquals(1, latest(viewModel.refunds()).size());
    }

    @Test
    public void invalidRefundIsNotSent() {
        OrderDetailViewModel viewModel = new OrderDetailViewModel(repository);

        assertFalse(viewModel.refund(new RefundForm("20", "Za dużo", false, BigDecimal.TEN)));

        assertEquals("Do zwrotu zostało najwyżej 10,00 zł",
                latest(viewModel.messages()).getContentIfNotHandled().resolve(null));
        verify(repository, never()).refund(anyLong(), any());
    }
}
