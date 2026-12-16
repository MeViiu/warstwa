package pl.warstwa.app.ui.discounts;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.DiscountDto;
import pl.warstwa.app.databinding.DialogDiscountFormBinding;
import pl.warstwa.app.databinding.FragmentDiscountsBinding;
import pl.warstwa.app.databinding.ItemPurchaseOrderBinding;
import pl.warstwa.app.domain.DiscountForm;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.ui.common.BaseFragment;

/** Kody rabatowe: lista z wykorzystaniem, dodawanie, edycja, wyłączanie i kosz. */
public final class DiscountsFragment extends BaseFragment<FragmentDiscountsBinding> {

    private DiscountsViewModel viewModel;

    @Override
    protected FragmentDiscountsBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentDiscountsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(DiscountsViewModel.class);
        Adapter adapter = new Adapter(this::showActions);
        setUpList(binding().list, adapter, R.string.discounts_empty, viewModel, viewModel::refresh);
        viewModel.codes().observe(getViewLifecycleOwner(), codes -> {
            adapter.submitList(codes);
            showEmpty(binding().list, codes.isEmpty());
        });
        binding().fabAddDiscount.setOnClickListener(button -> showForm(null));
        viewModel.refresh();
    }

    private void showActions(DiscountDto code) {
        String[] actions = {getString(R.string.discounts_edit), getString(R.string.discounts_trash)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(code.code())
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        showForm(code);
                    } else {
                        viewModel.moveToTrash(code);
                    }
                })
                .show();
    }

    private void showForm(DiscountDto existing) {
        DialogDiscountFormBinding form = DialogDiscountFormBinding.inflate(getLayoutInflater());
        form.spinnerDiscountType.setAdapter(choices(DiscountForm.TYPE_LABELS));
        form.spinnerDiscountScope.setAdapter(choices(DiscountForm.SCOPE_LABELS));
        form.checkDiscountActive.setChecked(true);
        if (existing != null) {
            form.editDiscountCode.setText(existing.code());
            form.editDiscountDescription.setText(existing.description());
            form.spinnerDiscountType.setSelection(DiscountForm.typeIndexOf(existing));
            form.editDiscountValue.setText(plain(existing.value()));
            form.spinnerDiscountScope.setSelection(DiscountForm.scopeIndexOf(existing));
            form.editDiscountMin.setText(plain(existing.minOrderValue()));
            form.editDiscountMaxUses.setText(existing.maxUses() == null ? "" : String.valueOf(existing.maxUses()));
            form.editDiscountFrom.setText(existing.validFrom());
            form.editDiscountUntil.setText(existing.validUntil());
            form.checkDiscountActive.setChecked(existing.active());
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? R.string.discounts_new : R.string.discounts_edit)
                .setView(form.getRoot())
                .setPositiveButton(R.string.form_save, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(click -> {
            DiscountForm values = new DiscountForm(text(form.editDiscountCode), text(form.editDiscountDescription),
                    form.spinnerDiscountType.getSelectedItemPosition(), text(form.editDiscountValue),
                    form.spinnerDiscountScope.getSelectedItemPosition(), text(form.editDiscountMin),
                    text(form.editDiscountMaxUses), text(form.editDiscountFrom), text(form.editDiscountUntil),
                    form.checkDiscountActive.isChecked());
            if (viewModel.save(existing == null ? null : existing.id(), values)) {
                dialog.dismiss();
            }
        }));
        dialog.show();
    }

    private ArrayAdapter<String> choices(String[] labels) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private static String plain(java.math.BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static String text(android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    /** Ten sam układ karty co zamówienia u dostawców: kod, stan, wartość, warunki i wykorzystanie. */
    private static final class Adapter extends ListAdapter<DiscountDto, Adapter.Holder> {

        private static final DiffUtil.ItemCallback<DiscountDto> DIFF = new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull DiscountDto oldItem, @NonNull DiscountDto newItem) {
                return oldItem.id() == newItem.id();
            }

            @Override
            public boolean areContentsTheSame(@NonNull DiscountDto oldItem, @NonNull DiscountDto newItem) {
                return oldItem.equals(newItem);
            }
        };

        private final Consumer<DiscountDto> onClick;

        Adapter(Consumer<DiscountDto> onClick) {
            super(DIFF);
            this.onClick = onClick;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemPurchaseOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            DiscountDto code = getItem(position);
            ItemPurchaseOrderBinding binding = holder.binding;
            Context context = binding.getRoot().getContext();
            binding.textPoNumber.setText(code.code());
            binding.textPoStatus.setText(code.active() ? R.string.discounts_active : R.string.discounts_inactive);
            binding.textPoStatus.setTextColor(ContextCompat.getColor(context,
                    code.active() ? R.color.status_ok : R.color.muted));
            binding.textPoSupplier.setText(code.description() == null
                    ? "-" + code.valueLabel() : "-" + code.valueLabel() + " · " + code.description());
            binding.textPoLines.setText(code.conditionsLabel());
            binding.textPoDate.setText(code.usageLabel());
            binding.getRoot().setOnClickListener(view -> onClick.accept(code));
        }

        static final class Holder extends RecyclerView.ViewHolder {

            private final ItemPurchaseOrderBinding binding;

            Holder(ItemPurchaseOrderBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
