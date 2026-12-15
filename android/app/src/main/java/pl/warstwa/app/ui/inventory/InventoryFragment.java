package pl.warstwa.app.ui.inventory;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DividerItemDecoration;

import pl.warstwa.app.R;
import pl.warstwa.app.data.session.StaffRole;
import pl.warstwa.app.databinding.FragmentInventoryBinding;
import pl.warstwa.app.domain.InventoryItem;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.ProductItem;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.Dialogs;

/** Magazyn produkcyjny (tylko pracownicy z dostępem) i magazyn sprzedażowy. */
public final class InventoryFragment extends BaseFragment<FragmentInventoryBinding> {

    private InventoryViewModel viewModel;
    private StaffRole role;

    @Override
    protected FragmentInventoryBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentInventoryBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(InventoryViewModel.class);
        role = role();

        InventoryAdapter adapter = new InventoryAdapter(this::showActions);
        setUpList(binding().list, adapter, R.string.inventory_empty, viewModel, viewModel::refresh);
        binding().list.recycler.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));

        if (!role.canSeeProductionWarehouse()) {
            binding().toggleWarehouse.setVisibility(View.GONE);
            viewModel.selectWarehouse(Warehouse.SALES);
        }
        binding().toggleWarehouse.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.selectWarehouse(checkedId == R.id.button_sales ? Warehouse.SALES : Warehouse.PRODUCTION);
            }
        });
        binding().fabAdd.setOnClickListener(button -> addNew());

        binding().fabAdd.setVisibility(role.canEditInventory() ? View.VISIBLE : View.GONE);
        viewModel.items().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            showEmpty(binding().list, items.isEmpty());
        });
        viewModel.refresh();
    }

    private void showActions(InventoryItem item, View anchor) {
        if (!role.canEditInventory()) {
            return;
        }
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.inventory_item);
        popup.getMenu().findItem(R.id.item_trash).setVisible(role.canUseTrash());
        popup.getMenu().findItem(R.id.item_photos).setVisible(item instanceof ProductItem);
        popup.setOnMenuItemClickListener(menuItem -> onAction(menuItem, item));
        popup.show();
    }

    private boolean onAction(MenuItem menuItem, InventoryItem item) {
        int id = menuItem.getItemId();
        if (id == R.id.item_restock) {
            Dialogs.askAmount(requireContext(),
                    getString(R.string.restock_title, item.getName()),
                    getString(R.string.restock_hint, item.getUnit()),
                    "szt.".equals(item.getUnit()),
                    amount -> viewModel.restock(item, amount));
            return true;
        }
        if (id == R.id.item_edit) {
            edit(item);
            return true;
        }
        if (id == R.id.item_photos) {
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, ProductPhotosFragment.newInstance(item.getId(), item.getName()))
                    .addToBackStack(null)
                    .commit();
            return true;
        }
        if (id == R.id.item_trash) {
            viewModel.moveToTrash(item);
            return true;
        }
        return false;
    }

    /** Przycisk + dodaje pozycję do magazynu, który jest właśnie wybrany. */
    private void addNew() {
        if (viewModel.warehouse().getValue() == Warehouse.SALES) {
            ProductFormDialog.show(requireContext(), null, form -> viewModel.saveProduct(null, form));
        } else {
            MaterialFormDialog.show(requireContext(), null, form -> viewModel.saveMaterial(null, form));
        }
    }

    private void edit(InventoryItem item) {
        if (item instanceof ProductItem product) {
            ProductFormDialog.show(requireContext(), product, form -> viewModel.saveProduct(product.getId(), form));
        } else if (item instanceof MaterialItem material) {
            MaterialFormDialog.show(requireContext(), material, form -> viewModel.saveMaterial(material.getId(), form));
        }
    }
}