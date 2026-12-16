package pl.warstwa.app.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;

import java.util.List;

import pl.warstwa.app.common.Resource;
import pl.warstwa.app.data.remote.WarstwaApi;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.OrderStatusRequest;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.remote.dto.RefundRequest;
import pl.warstwa.app.domain.OrderStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Zamówienia ze sklepu WWW, zmiana ich statusu oraz obsługa zwrotów. */
public class OrderRepository extends BaseRepository {

    private final WarstwaApi api;

    public OrderRepository(WarstwaApi api, Gson gson) {
        super(gson);
        this.api = api;
    }

    public LiveData<Resource<List<OrderDto>>> orders() {
        return execute(api.getOrders());
    }

    public LiveData<Resource<OrderDto>> order(long id) {
        return execute(api.getOrder(id));
    }

    public LiveData<Resource<OrderDto>> changeStatus(long id, OrderStatus next) {
        return execute(api.changeOrderStatus(id, new OrderStatusRequest(next.name())));
    }

    public LiveData<Resource<List<RefundDto>>> refunds(long orderId) {
        return execute(api.getOrderRefunds(orderId));
    }

    public LiveData<Resource<RefundDto>> refund(long orderId, RefundRequest request) {
        return execute(api.refundOrder(orderId, request));
    }

    private <T> LiveData<Resource<T>> execute(Call<T> call) {
        MutableLiveData<Resource<T>> result = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Resource.success(response.body()));
                } else {
                    result.postValue(Resource.error(parseError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                result.postValue(Resource.error(mapFailure(t)));
            }
        });
        return result;
    }
}