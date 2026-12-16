package pl.warstwa.app.ui.inventory;

import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.DialogProductFormBinding;
import pl.warstwa.app.domain.ProductForm;
import pl.warstwa.app.domain.ProductCategory;
import pl.warstwa.app.domain.ProductItem;
import pl.warstwa.app.domain.ProductListing;
import pl.warstwa.app.domain.ProductPersonalization;

/** Nowy lub edytowany produkt magazynu sprzedażowego: nazwy PL/EN, dane sklepu WWW i napis klienta. */
final class ProductFormDialog {

    /** Podpowiedź długości napisu przy włączaniu personalizacji, np. na imię. */
    private static final int DEFAULT_TEXT_LENGTH = 12;

    private ProductFormDialog() {
    }

    /** {@code existing} == null oznacza nowy produkt. */
    static void show(Context context, ProductItem existing, Consumer<ProductForm> onSave) {
        DialogProductFormBinding binding = DialogProductFormBinding.inflate(LayoutInflater.from(context));
        setChoices(binding.spinnerCategory, ProductCategory.labels());
        setChoices(binding.spinnerMaterial, ProductListing.MATERIALS);
        ProductListing listing = existing == null ? ProductListing.defaults() : existing.getListing();
        binding.spinnerCategory.setSelection(listing.category().ordinal());
        binding.spinnerMaterial.setSelection(Math.max(0, indexOf(ProductListing.MATERIALS, listing.material())));
        binding.editProductColor.setText(listing.color());
        binding.editProductDescription.setText(listing.description());
        binding.editProductDescriptionEn.setText(listing.descriptionEn());
        binding.editProductLeadTime.setText(String.valueOf(listing.leadTimeDays()));
        binding.checkProductFeatured.setChecked(listing.featured());
        ProductPersonalization personalization =
                existing == null ? ProductPersonalization.NONE : existing.getPersonalization();
        binding.checkPersonalization.setOnCheckedChangeListener((box, checked) ->
                binding.groupPersonalization.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.checkPersonalization.setChecked(personalization.enabled());
        binding.groupPersonalization.setVisibility(personalization.enabled() ? View.VISIBLE : View.GONE);
        binding.editPersonalizationLabel.setText(personalization.label());
        binding.editPersonalizationLabelEn.setText(personalization.labelEn());
        binding.editPersonalizationLength.setText(personalization.enabled()
                ? String.valueOf(personalization.maxLength()) : String.valueOf(DEFAULT_TEXT_LENGTH));
        binding.checkPersonalizationRequired.setChecked(personalization.required());
        binding.editPersonalizationSurcharge.setText(personalization.enabled() ? plain(personalization.surcharge()) : "");
        if (existing != null) {
            binding.editSku.setText(existing.getSku());
            binding.editProductName.setText(existing.getName());
            binding.editProductNameEn.setText(existing.getNameEn());
            binding.editPrice.setText(plain(existing.getPrice()));
            binding.editProductQuantity.setText(plain(existing.getQuantity()));
            binding.editProductQuantity.setVisibility(View.GONE);
            binding.editProductMinQuantity.setText(plain(existing.getMinQuantity()));
            binding.editProductLocation.setText(existing.getLocation());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? R.string.product_new : R.string.product_edit)
                .setView(binding.getRoot())
                .setPositiveButton(R.string.form_save, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            ProductForm form = new ProductForm(text(binding.editSku), text(binding.editProductName),
                    text(binding.editProductNameEn), text(binding.editPrice), text(binding.editProductQuantity),
                    text(binding.editProductMinQuantity), text(binding.editProductLocation))
                    .withShop(ProductCategory.values()[binding.spinnerCategory.getSelectedItemPosition()],
                            material(binding.spinnerMaterial.getSelectedItemPosition()), text(binding.editProductColor),
                            text(binding.editProductDescription), text(binding.editProductDescriptionEn),
                            binding.checkProductFeatured.isChecked(), text(binding.editProductLeadTime))
                    .withPersonalization(binding.checkPersonalization.isChecked(),
                            text(binding.editPersonalizationLabel), text(binding.editPersonalizationLabelEn),
                            text(binding.editPersonalizationLength), binding.checkPersonalizationRequired.isChecked(),
                            text(binding.editPersonalizationSurcharge));
            Optional<String> error = form.validate();
            if (error.isPresent()) {
                binding.textProductError.setText(error.get());
                binding.textProductError.setVisibility(View.VISIBLE);
                return;
            }
            onSave.accept(form);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static void setChoices(Spinner spinner, String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(spinner.getContext(), android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    /** Pozycja 0 listy materiałów to „nie podano”. */
    private static String material(int position) {
        return position <= 0 ? null : ProductListing.MATERIALS[position];
    }

    private static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }

    /** Liczba bez spacji tysięcy, żeby po edycji dało się ją z powrotem odczytać. */
    private static String plain(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String text(EditText field) {
        return field.getText().toString();
    }
}
