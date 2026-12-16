package pl.warstwa.app.ui.inventory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pl.warstwa.app.databinding.ItemInventoryBinding;
import pl.warstwa.app.domain.InventoryItem;

/** Jedna lista dla obu magazynów: wygląd wiersza zależy od tego, co zwróci konkretna pozycja. */
final class InventoryAdapter extends ListAdapter<InventoryItem, InventoryAdapter.Holder> {

    interface OnItemClick {
        void onItemClick(InventoryItem item, View anchor);
    }

    private static final DiffUtil.ItemCallback<InventoryItem> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull InventoryItem oldItem, @NonNull InventoryItem newItem) {
            return oldItem.getId() == newItem.getId() && oldItem.warehouse() == newItem.warehouse();
        }

        @Override
        public boolean areContentsTheSame(@NonNull InventoryItem oldItem, @NonNull InventoryItem newItem) {
            return oldItem.getName().equals(newItem.getName())
                    && oldItem.subtitle().equals(newItem.subtitle())
                    && oldItem.formattedQuantity().equals(newItem.formattedQuantity())
                    && oldItem.isLow() == newItem.isLow();
        }
    };

    private final OnItemClick listener;

    InventoryAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemInventoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemInventoryBinding binding;

        Holder(ItemInventoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(InventoryItem item, OnItemClick listener) {
            binding.textName.setText(item.getName());
            binding.textSubtitle.setText(item.subtitle());
            binding.textQuantity.setText(item.formattedQuantity());
            binding.textLow.setVisibility(item.isLow() ? View.VISIBLE : View.GONE);
            binding.viewDot.getBackground().mutate().setTint(item.accentColor());
            binding.getRoot().setOnClickListener(view -> listener.onItemClick(item, view));
        }
    }
}
