package pl.warstwa.app.ui.purchasing;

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
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.databinding.ItemPurchaseOrderBinding;
import pl.warstwa.app.domain.Dates;
import pl.warstwa.app.domain.PurchaseStatus;

final class PurchaseOrderAdapter extends ListAdapter<PurchaseOrderDto, PurchaseOrderAdapter.Holder> {

    private static final DiffUtil.ItemCallback<PurchaseOrderDto> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull PurchaseOrderDto oldItem, @NonNull PurchaseOrderDto newItem) {
            return oldItem.id() == newItem.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull PurchaseOrderDto oldItem, @NonNull PurchaseOrderDto newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Consumer<PurchaseOrderDto> onClick;

    PurchaseOrderAdapter(Consumer<PurchaseOrderDto> onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemPurchaseOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PurchaseOrderDto order = getItem(position);
        ItemPurchaseOrderBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        PurchaseStatus status = order.purchaseStatus();
        binding.textPoNumber.setText(order.number());
        binding.textPoStatus.setText(status.label());
        binding.textPoStatus.setTextColor(ContextCompat.getColor(context, statusColor(status)));
        binding.textPoSupplier.setText(order.supplierName());
        binding.textPoLines.setText(order.linesSummary());
        binding.textPoDate.setText(Dates.display(order.createdAt(), ZoneId.systemDefault()));
        binding.getRoot().setOnClickListener(view -> onClick.accept(order));
    }

    static int statusColor(PurchaseStatus status) {
        return switch (status) {
            case DRAFT -> R.color.muted;
            case ORDERED -> R.color.status_warn;
            case RECEIVED -> R.color.status_ok;
            case CANCELLED, UNKNOWN -> R.color.status_bad;
        };
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemPurchaseOrderBinding binding;

        Holder(ItemPurchaseOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
