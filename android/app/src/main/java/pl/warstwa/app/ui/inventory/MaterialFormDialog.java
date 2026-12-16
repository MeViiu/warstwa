package pl.warstwa.app.ui.inventory;

import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Optional;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.DialogMaterialFormBinding;
import pl.warstwa.app.domain.MaterialForm;
import pl.warstwa.app.domain.MaterialItem;
import pl.warstwa.app.domain.Numbers;

/** Formularz nowego lub edytowanego materiału (filament albo akcesorium). */
final class MaterialFormDialog {

    private MaterialFormDialog() {
    }

    /** {@code existing} == null oznacza nowy materiał. */
    static void show(Context context, MaterialItem existing, Consumer<MaterialForm> onSave) {
        DialogMaterialFormBinding binding = DialogMaterialFormBinding.inflate(LayoutInflater.from(context));
        binding.spinnerMaterial.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, MaterialForm.FILAMENT_MATERIALS));
        binding.radioKind.setOnCheckedChangeListener((group, checkedId) ->
                showFieldsFor(binding, checkedId == R.id.radio_filament));
        if (existing != null) {
            fill(binding, existing);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? R.string.form_new_material : R.string.form_edit_material)
                .setView(binding.getRoot())
                .setPositiveButton(R.string.form_save, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            MaterialForm form = read(binding);
            Optional<String> error = form.validate();
            if (error.isPresent()) {
                binding.textFormError.setText(error.get());
                binding.textFormError.setVisibility(View.VISIBLE);
                return;
            }
            onSave.accept(form);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static void fill(DialogMaterialFormBinding binding, MaterialItem item) {
        binding.radioKind.check(item.isFilament() ? R.id.radio_filament : R.id.radio_accessory);
        binding.radioFilament.setEnabled(false);
        binding.radioAccessory.setEnabled(false);
        binding.editName.setText(item.getName());
        binding.spinnerMaterial.setSelection(Math.max(0, MaterialForm.FILAMENT_MATERIALS.indexOf(item.getMaterial())));
        binding.editColor.setText(item.getColorHex());
        binding.editCategory.setText(item.getCategory());
        binding.editQuantity.setText(Numbers.formatQuantity(item.getQuantity()));
        binding.editQuantity.setVisibility(View.GONE);
        binding.editMinQuantity.setText(Numbers.formatQuantity(item.getMinQuantity()));
        binding.editLocation.setText(item.getLocation());
    }

    private static void showFieldsFor(DialogMaterialFormBinding binding, boolean filament) {
        binding.groupFilament.setVisibility(filament ? View.VISIBLE : View.GONE);
        binding.editCategory.setVisibility(filament ? View.GONE : View.VISIBLE);
    }

    private static MaterialForm read(DialogMaterialFormBinding binding) {
        boolean filament = binding.radioKind.getCheckedRadioButtonId() == R.id.radio_filament;
        return new MaterialForm(
                filament ? MaterialItem.KIND_FILAMENT : MaterialItem.KIND_ACCESSORY,
                text(binding.editName),
                (String) binding.spinnerMaterial.getSelectedItem(),
                text(binding.editColor),
                text(binding.editCategory),
                text(binding.editQuantity),
                text(binding.editMinQuantity),
                text(binding.editLocation));
    }

    private static String text(EditText field) {
        return field.getText().toString();
    }
}
