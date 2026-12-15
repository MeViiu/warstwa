package pl.warstwa.app.ui.employees;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DividerItemDecoration;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.databinding.FragmentEmployeesBinding;
import pl.warstwa.app.ui.common.BaseFragment;

/** Konta pracowników: kierownik je przegląda, właściciel dodaje i zmienia (rola, aktywność, hasło). */
public final class EmployeesFragment extends BaseFragment<FragmentEmployeesBinding> {

    private EmployeesViewModel viewModel;

    @Override
    protected FragmentEmployeesBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentEmployeesBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(EmployeesViewModel.class);
        boolean canManage = role().canManageEmployees();

        EmployeeAdapter adapter = new EmployeeAdapter(employee -> {
            if (canManage) {
                edit(employee);
            }
        });
        setUpList(binding().list, adapter, R.string.employees_empty, viewModel, viewModel::refresh);
        binding().list.recycler.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        binding().fabAddEmployee.setVisibility(canManage ? View.VISIBLE : View.GONE);
        binding().fabAddEmployee.setOnClickListener(button -> edit(null));
        viewModel.employees().observe(getViewLifecycleOwner(), employees -> {
            adapter.submitList(employees);
            showEmpty(binding().list, employees.isEmpty());
        });
        viewModel.refresh();
    }

    private void edit(EmployeeDto employee) {
        EmployeeFormDialog.show(requireContext(), employee,
                form -> viewModel.save(employee == null ? null : employee.id(), form));
    }
}
