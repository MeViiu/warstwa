package pl.warstwa.app.ui.trash;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.ZoneId;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.ItemTrashBinding;
import pl.warstwa.app.domain.TrashEntry;

final class TrashAdapter extends ListAdapter<TrashEntry, TrashAdapter.Holder> {

    private static final DiffUtil.ItemCallback<TrashEntry> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull TrashEntry oldItem, @NonNull TrashEntry newItem) {
            return oldItem.id() == newItem.id() && oldItem.warehouse() == newItem.warehouse();
        }

        @Override
        public boolean areContentsTheSame(@NonNull TrashEntry oldItem, @NonNull TrashEntry newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Consumer<TrashEntry> onRestore;
    private final Consumer<TrashEntry> onDelete;
    private final boolean canDeletePermanently;

    TrashAdapter(Consumer<TrashEntry> onRestore, Consumer<TrashEntry> onDelete, boolean canDeletePermanently) {
        super(DIFF);
        this.onRestore = onRestore;
        this.onDelete = onDelete;
        this.canDeletePermanently = canDeletePermanently;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemTrashBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TrashEntry entry = getItem(position);
        ItemTrashBinding binding = holder.binding;
        binding.textName.setText(entry.name());
        binding.textDeletedAt.setText(binding.getRoot().getContext()
                .getString(R.string.trash_deleted_at, entry.displayDate(ZoneId.systemDefault())));
        binding.buttonRestore.setOnClickListener(view -> onRestore.accept(entry));
        binding.buttonDelete.setVisibility(canDeletePermanently ? View.VISIBLE : View.GONE);
        binding.buttonDelete.setOnClickListener(view -> onDelete.accept(entry));
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemTrashBinding binding;

        Holder(ItemTrashBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
