package pl.warstwa.app.ui.trash;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.FragmentTrashBinding;
import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.Dialogs;

public final class TrashFragment extends BaseFragment<FragmentTrashBinding> {

    private TrashViewModel viewModel;

    @Override
    protected FragmentTrashBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentTrashBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(TrashViewModel.class);

        TrashAdapter adapter = new TrashAdapter(viewModel::restore, this::confirmDelete, role().canDeletePermanently());
        setUpList(binding().list, adapter, R.string.trash_empty, viewModel, viewModel::load);
        binding().toggleTrash.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.select(checkedId == R.id.button_trash_products ? Warehouse.SALES : Warehouse.PRODUCTION);
            }
        });
        viewModel.entries().observe(getViewLifecycleOwner(), entries -> {
            adapter.submitList(entries);
            showEmpty(binding().list, entries.isEmpty());
        });
        viewModel.load();
    }

    private void confirmDelete(TrashEntry entry) {
        Dialogs.confirm(requireContext(),
                getString(R.string.trash_confirm_title),
                getString(R.string.trash_confirm_message, entry.name()),
                () -> viewModel.deletePermanently(entry));
    }
}
