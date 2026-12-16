package pl.warstwa.app.ui.emails;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.ZoneId;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.EmailDto;
import pl.warstwa.app.databinding.FragmentListBinding;
import pl.warstwa.app.databinding.ItemPurchaseOrderBinding;
import pl.warstwa.app.domain.Dates;
import pl.warstwa.app.ui.common.BaseFragment;

/** Maile do klientów: potwierdzenia zamówień i zmiany etapów, z informacją, czy wyszły. */
public final class EmailsFragment extends BaseFragment<FragmentListBinding> {

    @Override
    protected FragmentListBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentListBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        EmailsViewModel viewModel = viewModel(EmailsViewModel.class);
        Adapter adapter = new Adapter(this::show);
        setUpList(binding(), adapter, R.string.emails_empty, viewModel, viewModel::refresh);
        viewModel.emails().observe(getViewLifecycleOwner(), emails -> {
            adapter.submitList(emails);
            showEmpty(binding(), emails.isEmpty());
        });
        viewModel.refresh();
    }

    private void show(EmailDto email) {
        String error = email.lastError() == null ? "" : "\n\n" + getString(R.string.emails_error, email.lastError());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(email.subject())
                .setMessage(getString(R.string.emails_to, email.recipient()) + "\n\n" + email.body() + error)
                .setPositiveButton(R.string.purchasing_close, null)
                .show();
    }

    /** Ten sam układ karty co zamówienia u dostawców: temat, status, odbiorca, początek treści i data. */
    private static final class Adapter extends ListAdapter<EmailDto, Adapter.Holder> {

        private static final DiffUtil.ItemCallback<EmailDto> DIFF = new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull EmailDto oldItem, @NonNull EmailDto newItem) {
                return oldItem.id() == newItem.id();
            }

            @Override
            public boolean areContentsTheSame(@NonNull EmailDto oldItem, @NonNull EmailDto newItem) {
                return oldItem.equals(newItem);
            }
        };

        private final Consumer<EmailDto> onClick;

        Adapter(Consumer<EmailDto> onClick) {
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
            EmailDto email = getItem(position);
            ItemPurchaseOrderBinding binding = holder.binding;
            Context context = binding.getRoot().getContext();
            binding.textPoNumber.setText(email.subject());
            binding.textPoStatus.setText(email.statusLabel());
            binding.textPoStatus.setTextColor(ContextCompat.getColor(context,
                    email.problem() ? R.color.status_bad : R.color.status_ok));
            binding.textPoSupplier.setText(email.recipient());
            String body = email.body() == null ? "" : email.body().replace('\n', ' ');
            binding.textPoLines.setText(body.length() > 90 ? body.substring(0, 90) + "…" : body);
            binding.textPoDate.setText(Dates.display(email.createdAt(), ZoneId.systemDefault()));
            binding.getRoot().setOnClickListener(view -> onClick.accept(email));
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
