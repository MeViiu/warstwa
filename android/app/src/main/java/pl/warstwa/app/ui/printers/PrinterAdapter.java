package pl.warstwa.app.ui.printers;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.PrinterStatusDto;
import pl.warstwa.app.databinding.ItemPrinterBinding;
import pl.warstwa.app.domain.Colors;
import pl.warstwa.app.domain.Numbers;

/** Karta drukarki: zadanie, postęp, temperatury i cztery sloty AMS w kolorach szpul. */
final class PrinterAdapter extends ListAdapter<PrinterStatusDto, PrinterAdapter.Holder> {

    private static final int SLOT_MARGIN_DP = 3;
    private static final int SLOT_PADDING_DP = 6;

    private static final DiffUtil.ItemCallback<PrinterStatusDto> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull PrinterStatusDto oldItem, @NonNull PrinterStatusDto newItem) {
            return oldItem.printer().id() == newItem.printer().id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull PrinterStatusDto oldItem, @NonNull PrinterStatusDto newItem) {
            return oldItem.equals(newItem);
        }
    };

    PrinterAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemPrinterBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemPrinterBinding binding;

        Holder(ItemPrinterBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(PrinterStatusDto status) {
            Context context = binding.getRoot().getContext();
            boolean printing = "RUNNING".equals(status.state()) || "PAUSED".equals(status.state());

            binding.textPrinterName.setText(context.getString(R.string.printer_title,
                    status.printer().name(), status.printer().model()));
            binding.textState.setText(stateLabel(status.state()));
            binding.textState.setTextColor(ContextCompat.getColor(context, stateColor(status.state())));
            binding.textJob.setText(status.jobName() == null ? "—" : status.jobName());
            binding.progressJob.setVisibility(printing ? View.VISIBLE : View.GONE);
            binding.progressJob.setProgressCompat(status.progressPercent(), false);
            binding.textLayers.setVisibility(printing ? View.VISIBLE : View.GONE);
            binding.textLayers.setText(context.getString(R.string.printer_layers,
                    status.layer(), status.totalLayers(), status.remainingMinutes()));
            binding.textTemperatures.setText(context.getString(R.string.printer_temperatures,
                    status.nozzleTemperature(), status.bedTemperature()));

            binding.containerAms.removeAllViews();
            if (status.ams() != null) {
                for (PrinterStatusDto.Slot slot : status.ams()) {
                    binding.containerAms.addView(slotView(context, slot));
                }
            }
        }

        private static TextView slotView(Context context, PrinterStatusDto.Slot slot) {
            float density = context.getResources().getDisplayMetrics().density;
            TextView view = new TextView(context);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            int margin = Math.round(SLOT_MARGIN_DP * density);
            params.setMargins(margin, 0, margin, 0);
            view.setLayoutParams(params);
            int padding = Math.round(SLOT_PADDING_DP * density);
            view.setPadding(padding, padding, padding, padding);
            view.setGravity(Gravity.CENTER);
            view.setTextSize(11);
            view.setBackgroundResource(R.drawable.bg_slot);

            boolean empty = slot.material() == null;
            int color = empty ? Colors.NEUTRAL : Colors.parse(slot.colorHex());
            view.getBackground().mutate().setTint(color);
            view.setTextColor(Colors.isDark(color) ? Color.WHITE : Color.BLACK);
            view.setTypeface(Typeface.MONOSPACE, slot.active() ? Typeface.BOLD : Typeface.NORMAL);
            view.setText(empty
                    ? context.getString(R.string.printer_ams_empty)
                    : (slot.low() ? "! " : "") + slot.material() + "\n" + remainLabel(slot));
            return view;
        }

        /** Procent z RFID, a gdy go nie ma (szpule innych firm), stan w gramach z magazynu. */
        private static String remainLabel(PrinterStatusDto.Slot slot) {
            if (slot.remainPercent() >= 0) {
                return slot.remainPercent() + "%";
            }
            return slot.stockFilamentGrams() == null ? "?" : Numbers.formatQuantity(slot.stockFilamentGrams()) + " g";
        }

        private static String stateLabel(String state) {
            return switch (state == null ? "" : state) {
                case "RUNNING" -> "DRUKUJE";
                case "PAUSED" -> "PAUZA";
                case "FINISHED" -> "GOTOWE";
                case "FAILED" -> "BŁĄD";
                case "OFFLINE" -> "OFFLINE";
                case "PREPARING" -> "PRZYGOTOWANIE";
                default -> "WOLNA";
            };
        }

        private static int stateColor(String state) {
            return switch (state == null ? "" : state) {
                case "RUNNING", "FINISHED" -> R.color.status_ok;
                case "PAUSED", "PREPARING" -> R.color.status_warn;
                case "FAILED", "OFFLINE" -> R.color.status_bad;
                default -> R.color.muted;
            };
        }
    }
}
