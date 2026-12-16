package pl.warstwa.app.ui.inventory;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import pl.warstwa.app.databinding.ItemPhotoBinding;

/** Siatka miniatur; pierwsza ma oznaczenie „Główne”. */
final class PhotoAdapter extends ListAdapter<Long, PhotoAdapter.Holder> {

    private static final DiffUtil.ItemCallback<Long> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull Long oldItem, @NonNull Long newItem) {
            return oldItem.equals(newItem);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Long oldItem, @NonNull Long newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final BiConsumer<Long, Consumer<Bitmap>> thumbnails;
    private final Consumer<Long> onClick;

    PhotoAdapter(BiConsumer<Long, Consumer<Bitmap>> thumbnails, Consumer<Long> onClick) {
        super(DIFF);
        this.thumbnails = thumbnails;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemPhotoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        long imageId = getItem(position);
        ItemPhotoBinding binding = holder.binding;
        binding.textMain.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
        binding.imagePhoto.setImageDrawable(null);
        binding.imagePhoto.setTag(imageId);
        thumbnails.accept(imageId, bitmap -> {
            // Widok mógł już zostać użyty dla innego zdjęcia podczas przewijania.
            if (bitmap != null && Long.valueOf(imageId).equals(binding.imagePhoto.getTag())) {
                binding.imagePhoto.setImageBitmap(bitmap);
            }
        });
        binding.getRoot().setOnClickListener(view -> onClick.accept(imageId));
    }

    @Override
    public void onCurrentListChanged(@NonNull List<Long> previous, @NonNull List<Long> current) {
        // Oznaczenie „Główne” zależy od pozycji, więc po zmianie kolejności odświeżamy wszystkie elementy.
        notifyItemRangeChanged(0, current.size());
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemPhotoBinding binding;

        Holder(ItemPhotoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
