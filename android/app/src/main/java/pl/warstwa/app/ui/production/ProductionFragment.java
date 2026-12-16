package pl.warstwa.app.ui.production;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pl.warstwa.app.R;
import pl.warstwa.app.data.local.entity.RecipeWithItems;
import pl.warstwa.app.databinding.FragmentListBinding;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.Dialogs;

/** Receptury z informacją, ile sztuk da się wyprodukować i który materiał ogranicza produkcję. */
public final class ProductionFragment extends BaseFragment<FragmentListBinding> {

    private ProductionViewModel viewModel;

    @Override
    protected FragmentListBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentListBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(ProductionViewModel.class);
        RecipeAdapter adapter = new RecipeAdapter(this::askUnits, role().canProduce());
        setUpList(binding(), adapter, R.string.production_empty, viewModel, viewModel::refresh);
        viewModel.recipes().observe(getViewLifecycleOwner(), recipes -> {
            adapter.submitList(recipes);
            showEmpty(binding(), recipes.isEmpty());
        });
        viewModel.refresh();
    }

    private void askUnits(RecipeWithItems recipe) {
        Dialogs.askAmount(requireContext(),
                getString(R.string.production_units_title, recipe.recipe.productName),
                getString(R.string.production_units_hint),
                true,
                units -> viewModel.produce(recipe.recipe.id, units.intValueExact()));
    }
}
