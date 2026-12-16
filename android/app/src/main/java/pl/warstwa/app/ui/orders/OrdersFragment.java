package pl.warstwa.app.ui.orders;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.databinding.FragmentOrdersBinding;
import pl.warstwa.app.ui.common.BaseFragment;

/** Zamówienia (także ze sklepu WWW). Dotknięcie otwiera szczegóły ze zmianą statusu. */
public final class OrdersFragment extends BaseFragment<FragmentOrdersBinding> {

    private OrdersViewModel viewModel;

    @Override
    protected FragmentOrdersBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentOrdersBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(OrdersViewModel.class);
        OrderAdapter adapter = new OrderAdapter(this::openDetails);
        setUpList(binding().list, adapter, R.string.orders_empty, viewModel, viewModel::refresh);
        binding().toggleOrders.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.showOnlyActive(checkedId == R.id.button_orders_active);
            }
        });
        viewModel.orders().observe(getViewLifecycleOwner(), orders -> {
            adapter.submitList(orders);
            showEmpty(binding().list, orders.isEmpty());
        });
        viewModel.refresh();
    }

    private void openDetails(OrderDto order) {
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, OrderDetailFragment.newInstance(order.id()))
                .addToBackStack(null)
                .commit();
    }
}
