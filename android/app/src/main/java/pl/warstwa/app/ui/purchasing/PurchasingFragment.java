package pl.warstwa.app.ui.purchasing;

import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.remote.dto.SuggestionDto;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.databinding.DialogSupplierFormBinding;
import pl.warstwa.app.databinding.FragmentPurchasingBinding;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.PurchaseStatus;
import pl.warstwa.app.ui.common.BaseFragment;

/**
 * Dostawy: lista materiałów do domówienia, tworzenie zamówienia u dostawcy jednym przyciskiem
 * i prowadzenie zamówienia aż do przyjęcia dostawy na stan.
 */
public final class PurchasingFragment extends BaseFragment<FragmentPurchasingBinding> {

    private PurchasingViewModel viewModel;

    @Override
    protected FragmentPurchasingBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentPurchasingBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(PurchasingViewModel.class);
        PurchaseOrderAdapter adapter = new PurchaseOrderAdapter(this::showOrder);
        setUpList(binding().list, adapter, R.string.purchasing_empty, viewModel, viewModel::refresh);
        binding().buttonOrderSuggestions.setOnClickListener(button -> viewModel.loadSuppliers(this::chooseSupplier));
        viewModel.orders().observe(getViewLifecycleOwner(), orders -> {
            adapter.submitList(orders);
            showEmpty(binding().list, orders.isEmpty());
        });
        viewModel.suggestions().observe(getViewLifecycleOwner(), this::showSuggestions);
        viewModel.refresh();
    }

    private void showSuggestions(List<SuggestionDto> suggestions) {
        binding().buttonOrderSuggestions.setEnabled(!suggestions.isEmpty());
        binding().textSuggestions.setText(suggestions.isEmpty()
                ? getString(R.string.purchasing_no_suggestions)
                : suggestions.stream()
                        .map(suggestion -> getString(R.string.purchasing_suggestion_line, suggestion.materialName(),
                                Numbers.formatQuantity(suggestion.inStock()),
                                Numbers.formatQuantity(suggestion.suggestedQuantity()), suggestion.unit()))
                        .collect(Collectors.joining("\n")));
    }

    private void chooseSupplier(List<SupplierDto> suppliers) {
        String[] choices = new String[suppliers.size() + 1];
        for (int i = 0; i < suppliers.size(); i++) {
            choices[i] = suppliers.get(i).name();
        }
        choices[suppliers.size()] = getString(R.string.purchasing_new_supplier);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.purchasing_choose_supplier)
                .setItems(choices, (dialog, which) -> {
                    if (which < suppliers.size()) {
                        viewModel.orderSuggestionsFrom(suppliers.get(which).id());
                    } else {
                        addSupplier();
                    }
                })
                .setNegativeButton(R.string.form_cancel, null)
                .show();
    }

    private void addSupplier() {
        DialogSupplierFormBinding form = DialogSupplierFormBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.supplier_new)
                .setView(form.getRoot())
                .setPositiveButton(R.string.form_save, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(clicked -> {
            String name = form.editSupplierName.getText().toString().trim();
            String email = form.editSupplierEmail.getText().toString().trim();
            String error = name.isEmpty() ? getString(R.string.supplier_name_required)
                    : !email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()
                    ? getString(R.string.supplier_email_invalid) : null;
            if (error != null) {
                form.textSupplierError.setText(error);
                form.textSupplierError.setVisibility(View.VISIBLE);
                return;
            }
            viewModel.addSupplierAndOrderSuggestions(new SupplierRequest(name, email.isEmpty() ? null : email,
                    form.editSupplierPhone.getText().toString().trim(), null));
            dialog.dismiss();
        }));
        dialog.show();
    }

    /** Szczegóły zamówienia z przyciskiem kolejnego etapu (wysłanie, przyjęcie dostawy) i anulowaniem. */
    private void showOrder(PurchaseOrderDto order) {
        PurchaseStatus status = order.purchaseStatus();
        StringBuilder details = new StringBuilder(order.supplierName()).append("\n\n");
        for (PurchaseOrderDto.Line line : order.safeLines()) {
            details.append("• ").append(getString(R.string.purchasing_order_line, Numbers.formatQuantity(line.quantity()),
                    line.unit(), line.materialName(), Numbers.formatQuantity(line.inStock()))).append('\n');
        }
        if (order.hasKnownValue()) {
            details.append('\n').append(getString(R.string.purchasing_total, Numbers.formatMoney(order.total())));
        }
        if (order.receivedBy() != null) {
            details.append('\n').append(getString(R.string.purchasing_received_by, order.receivedBy()));
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(order.number() + " · " + status.label())
                .setMessage(details.toString().trim())
                .setNeutralButton(R.string.purchasing_close, null);
        for (PurchaseStatus next : status.allowedNext()) {
            if (next == PurchaseStatus.CANCELLED) {
                dialog.setNegativeButton(next.actionLabel(), (d, w) -> viewModel.changeStatus(order, next));
            } else {
                dialog.setPositiveButton(next.actionLabel(), (d, w) -> viewModel.changeStatus(order, next));
            }
        }
        dialog.show();
    }
}
