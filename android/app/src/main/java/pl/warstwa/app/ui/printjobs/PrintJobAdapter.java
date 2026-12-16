package pl.warstwa.app.ui.printjobs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.ZoneId;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.databinding.ItemPurchaseOrderBinding;
import pl.warstwa.app.domain.Dates;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.PrintJobStatus;

/** Karta zlecenia druku. Używa tego samego układu karty co zamówienia u dostawców (numer, status, dwa opisy, data). */
final class PrintJobAdapter extends ListAdapter<PrintRequestDto, PrintJobAdapter.Holder> {

    private static final DiffUtil.ItemCallback<PrintRequestDto> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull PrintRequestDto oldItem, @NonNull PrintRequestDto newItem) {
            return oldItem.id() == newItem.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull PrintRequestDto oldItem, @NonNull PrintRequestDto newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Consumer<PrintRequestDto> onClick;

    PrintJobAdapter(Consumer<PrintRequestDto> onClick) {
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
        PrintRequestDto request = getItem(position);
        ItemPurchaseOrderBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        PrintJobStatus status = request.jobStatus();
        binding.textPoNumber.setText(request.number());
        binding.textPoStatus.setText(request.paid()
                ? context.getString(R.string.print_jobs_status_paid, status.label()) : status.label());
        binding.textPoStatus.setTextColor(ContextCompat.getColor(context, statusColor(status)));
        binding.textPoSupplier.setText(context.getString(R.string.print_job_title, request.customerName(),
                Numbers.formatMoney(request.total())));
        binding.textPoLines.setText(request.fileName() + " · " + request.optionsSummary());
        binding.textPoDate.setText(Dates.display(request.orderedAt(), ZoneId.systemDefault()));
        binding.getRoot().setOnClickListener(view -> onClick.accept(request));
    }

    static int statusColor(PrintJobStatus status) {
        return switch (status) {
            case NEW -> R.color.brand_orange;
            case ACCEPTED, PRINTING -> R.color.status_warn;
            case SHIPPED -> R.color.status_ok;
            case REJECTED, CANCELLED, UNKNOWN -> R.color.status_bad;
        };
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemPurchaseOrderBinding binding;

        Holder(ItemPurchaseOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
