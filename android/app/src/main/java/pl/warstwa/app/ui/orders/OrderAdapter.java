package pl.warstwa.app.ui.orders;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.ZoneId;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.databinding.ItemOrderBinding;
import pl.warstwa.app.domain.Dates;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.OrderStatus;

final class OrderAdapter extends ListAdapter<OrderDto, OrderAdapter.Holder> {

    private static final DiffUtil.ItemCallback<OrderDto> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull OrderDto oldItem, @NonNull OrderDto newItem) {
            return oldItem.id() == newItem.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull OrderDto oldItem, @NonNull OrderDto newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Consumer<OrderDto> onClick;

    OrderAdapter(Consumer<OrderDto> onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        OrderDto order = getItem(position);
        ItemOrderBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        OrderStatus status = order.orderStatus();
        binding.textNumber.setText(order.number());
        binding.textStatus.setText(status.label());
        binding.textStatus.setTextColor(ContextCompat.getColor(context, statusColor(status)));
        binding.textCustomer.setText(order.customerName());
        binding.textItems.setText(order.itemsSummary());
        binding.textDate.setText(Dates.display(order.createdAt(), ZoneId.systemDefault()));
        binding.textTotal.setText(Numbers.formatMoney(order.total()));
        binding.getRoot().setOnClickListener(view -> onClick.accept(order));
    }

    static int statusColor(OrderStatus status) {
        return switch (status) {
            case NEW -> R.color.brand_orange;
            case PAID, IN_PRODUCTION -> R.color.status_warn;
            case SHIPPED -> R.color.status_ok;
            case CANCELLED, UNKNOWN -> R.color.muted;
        };
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemOrderBinding binding;

        Holder(ItemOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
