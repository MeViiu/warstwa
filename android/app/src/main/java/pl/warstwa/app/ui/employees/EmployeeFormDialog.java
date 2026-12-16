package pl.warstwa.app.ui.employees;

import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.session.StaffRole;
import pl.warstwa.app.databinding.DialogEmployeeFormBinding;
import pl.warstwa.app.domain.EmployeeForm;

/** Nowe konto albo edycja istniejącego. Login można ustawić tylko przy tworzeniu. */
final class EmployeeFormDialog {

    private static final List<StaffRole> ROLES = Arrays.asList(StaffRole.values());

    private EmployeeFormDialog() {
    }

    /** {@code existing} == null oznacza nowe konto. */
    static void show(Context context, EmployeeDto existing, Consumer<EmployeeForm> onSave) {
        DialogEmployeeFormBinding binding = DialogEmployeeFormBinding.inflate(LayoutInflater.from(context));
        List<String> roleNames = ROLES.stream().map(StaffRole::displayName).collect(Collectors.toList());
        binding.spinnerRole.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, roleNames));
        boolean creating = existing == null;
        if (!creating) {
            binding.editEmployeeUsername.setText(existing.username());
            binding.editEmployeeUsername.setEnabled(false);
            binding.editEmployeeFullName.setText(existing.fullName());
            binding.spinnerRole.setSelection(ROLES.indexOf(existing.staffRole()));
            binding.switchActive.setChecked(existing.active());
            binding.editEmployeePassword.setHint(R.string.employee_new_password);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(creating ? R.string.employee_add : R.string.employee_edit)
                .setView(binding.getRoot())
                .setPositiveButton(R.string.form_save, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            EmployeeForm form = new EmployeeForm(creating,
                    binding.editEmployeeUsername.getText().toString(),
                    binding.editEmployeeFullName.getText().toString(),
                    ROLES.get(binding.spinnerRole.getSelectedItemPosition()),
                    binding.switchActive.isChecked(),
                    binding.editEmployeePassword.getText().toString());
            Optional<String> error = form.validate();
            if (error.isPresent()) {
                binding.textEmployeeError.setText(error.get());
                binding.textEmployeeError.setVisibility(View.VISIBLE);
                return;
            }
            onSave.accept(form);
            dialog.dismiss();
        }));
        dialog.show();
    }
}
