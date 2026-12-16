package pl.warstwa.app.ui.production;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.databinding.ItemRecipeBinding;

final class RecipeAdapter extends ListAdapter<RecipeWithItems, RecipeAdapter.Holder> {

    private static final DiffUtil.ItemCallback<RecipeWithItems> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull RecipeWithItems oldItem, @NonNull RecipeWithItems newItem) {
            return oldItem.recipe.id == newItem.recipe.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull RecipeWithItems oldItem, @NonNull RecipeWithItems newItem) {
            return oldItem.recipe.maxUnits == newItem.recipe.maxUnits
                    && oldItem.recipe.productName.equals(newItem.recipe.productName)
                    && oldItem.ingredientsSummary().equals(newItem.ingredientsSummary());
        }
    };

    private final Consumer<RecipeWithItems> onProduce;
    private final boolean canProduce;

    RecipeAdapter(Consumer<RecipeWithItems> onProduce, boolean canProduce) {
        super(DIFF);
        this.onProduce = onProduce;
        this.canProduce = canProduce;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemRecipeBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RecipeWithItems recipe = getItem(position);
        ItemRecipeBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        binding.textProduct.setText(recipe.recipe.productName);
        binding.textIngredients.setText(recipe.ingredientsSummary());
        binding.textCapacity.setText(context.getString(R.string.production_capacity, recipe.recipe.maxUnits));
        binding.textBottleneck.setText(context.getString(R.string.production_bottleneck, recipe.recipe.bottleneck));
        binding.buttonProduce.setVisibility(canProduce ? View.VISIBLE : View.GONE);
        binding.buttonProduce.setEnabled(recipe.recipe.maxUnits > 0);
        binding.buttonProduce.setOnClickListener(view -> onProduce.accept(recipe));
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemRecipeBinding binding;

        Holder(ItemRecipeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
