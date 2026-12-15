package pl.warstwa.app.ui.printjobs;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.databinding.FragmentListBinding;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.PrintJobStatus;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.RefundDialog;

/**
 * Zlecenia druku z plików klientów: pełna wycena z rozbiciem kosztów i prowadzenie zlecenia
 * od sprawdzenia modelu do wysyłki.
 */
public final class PrintJobsFragment extends BaseFragment<FragmentListBinding> {

    private PrintJobsViewModel viewModel;

    @Override
    protected FragmentListBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentListBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(PrintJobsViewModel.class);
        PrintJobAdapter adapter = new PrintJobAdapter(this::showRequest);
        setUpList(binding(), adapter, R.string.print_jobs_empty, viewModel, viewModel::refresh);
        viewModel.requests().observe(getViewLifecycleOwner(), requests -> {
            adapter.submitList(requests);
            showEmpty(binding(), requests.isEmpty());
        });
        viewModel.refresh();
    }

    private void showRequest(PrintRequestDto request) {
        PrintJobStatus status = request.jobStatus();
        List<PrintJobStatus> next = status.allowedNext();
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(request.number() + " · " + status.label())
                .setView(content(request));
        if (role().canRefund() && request.canRefund()) {
            dialog.setNeutralButton(R.string.refund_action, (d, w) -> RefundDialog.show(requireContext(),
                    getString(R.string.refund_title, request.number()), request.refundable(),
                    next.contains(PrintJobStatus.CANCELLED) ? getString(R.string.refund_cancel_print) : null,
                    form -> viewModel.refund(request, form)));
        } else {
            dialog.setNeutralButton(R.string.purchasing_close, null);
        }
        if (!next.isEmpty()) {
            PrintJobStatus main = next.get(0);
            dialog.setPositiveButton(main.actionLabel(), (d, w) -> apply(request, main));
        }
        if (next.size() == 2) {
            PrintJobStatus other = next.get(1);
            dialog.setNegativeButton(other.actionLabel(), (d, w) -> apply(request, other));
        } else if (next.size() > 2) {
            dialog.setNegativeButton(R.string.print_jobs_more, (d, w) -> chooseOther(request, next.subList(1, next.size())));
        }
        dialog.show();
    }

    /**
     * Treść okna zlecenia: szczegóły i podglądy płyt w jednym przewijanym widoku. Dzięki temu przyciski
     * (np. „Potwierdź zlecenie”) zawsze zostają widoczne pod treścią, także przy długiej wycenie z podglądami.
     */
    private View content(PrintRequestDto request) {
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout column = new LinearLayout(requireContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(padding, padding / 2, padding, 0);
        TextView text = new TextView(requireContext());
        TextViewCompat.setTextAppearance(text, com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        text.setTextColor(MaterialColors.getColor(column, com.google.android.material.R.attr.colorOnSurfaceVariant));
        text.setText(details(request));
        text.setTextIsSelectable(true);
        // Podglądy płyt na górze: widać od razu, co klient zamówił, bez przewijania wyceny.
        View thumbnails = plateThumbnails(request);
        if (thumbnails != null) {
            column.addView(thumbnails);
        }
        column.addView(text);
        // Treść najwyżej na pół ekranu: reszta zostaje na tytuł i do trzech przycisków jeden pod drugim.
        int maxHeight = getResources().getDisplayMetrics().heightPixels / 2;
        ScrollView scroll = new ScrollView(requireContext()) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int limit = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED
                        ? maxHeight : Math.min(maxHeight, MeasureSpec.getSize(heightMeasureSpec));
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            }
        };
        scroll.addView(column);
        return scroll;
    }

    /** Podglądy płyt do druku (z projektu Bambu Studio) z numerem płyty, wczytywane w tle; null, gdy żadnej nie ma. */
    private View plateThumbnails(PrintRequestDto request) {
        List<PrintRequestDto.PlateInfo> plates = request.thumbnailsToShow();
        if (plates.isEmpty()) {
            return null;
        }
        float density = getResources().getDisplayMetrics().density;
        int side = (int) ((plates.size() == 1 ? 200 : 120) * density);
        int gap = (int) (12 * density);
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, gap, 0, gap);
        for (PrintRequestDto.PlateInfo plate : plates) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(0, 0, gap, 0);
            ImageView image = new ImageView(requireContext());
            image.setLayoutParams(new LinearLayout.LayoutParams(side, side));
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setContentDescription(getString(R.string.print_jobs_plate_preview, plate.number()));
            TextView caption = new TextView(requireContext());
            TextViewCompat.setTextAppearance(caption, com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
            caption.setText(getString(R.string.print_jobs_plate_caption, plate.number()));
            caption.setGravity(Gravity.CENTER_HORIZONTAL);
            caption.setLayoutParams(new LinearLayout.LayoutParams(side, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(image);
            card.addView(caption);
            row.addView(card);
            viewModel.plateThumbnail(request, plate.number(), bitmap -> {
                if (bitmap != null && isAdded()) {
                    image.setImageBitmap(bitmap);
                } else {
                    card.setVisibility(View.GONE);
                }
            });
        }
        HorizontalScrollView scroll = new HorizontalScrollView(requireContext());
        scroll.addView(row);
        return scroll;
    }

    private void chooseOther(PrintRequestDto request, List<PrintJobStatus> options) {
        String[] labels = new String[options.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = options.get(i).actionLabel();
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(request.number())
                .setItems(labels, (d, which) -> apply(request, options.get(which)))
                .setNegativeButton(R.string.form_cancel, null)
                .show();
    }

    /** Odrzucenie wymaga wyjaśnienia dla klienta; pozostałe etapy przyjmują opcjonalną notatkę tylko przy potwierdzeniu. */
    private void apply(PrintRequestDto request, PrintJobStatus next) {
        if (!next.needsNote() && next != PrintJobStatus.ACCEPTED) {
            viewModel.changeStatus(request, next, null);
            return;
        }
        EditText note = new EditText(requireContext());
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setHint(next.needsNote() ? R.string.print_jobs_reject_hint : R.string.print_jobs_note_hint);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        note.setPadding(padding, padding / 2, padding, padding / 2);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(next.actionLabel())
                .setView(note)
                .setPositiveButton(next.actionLabel(), (d, w) -> viewModel.changeStatus(request, next, note.getText().toString()))
                .setNegativeButton(R.string.form_cancel, null)
                .show();
    }

    private String details(PrintRequestDto r) {
        PrintRequestDto.Quote q = r.quote();
        StringBuilder text = new StringBuilder()
                .append(r.customerName()).append('\n')
                .append(r.customerEmail()).append(r.customerPhone() == null ? "" : " · " + r.customerPhone()).append('\n')
                .append(r.inEnglish() ? getString(R.string.order_customer_english) + "\n" : "")
                .append(r.deliveryLabel()).append("\n\n")
                .append(getString(R.string.print_jobs_model, r.fileName(),
                        Numbers.formatQuantity(BigDecimal.valueOf(r.sizeX())),
                        Numbers.formatQuantity(BigDecimal.valueOf(r.sizeY())),
                        Numbers.formatQuantity(BigDecimal.valueOf(r.sizeZ())),
                        Numbers.formatQuantity(r.volumeCm3()))).append('\n')
                .append(r.singlePlate() ? getString(R.string.print_jobs_plate, r.plateLabel()) + "\n"
                        : r.plateCount() > 1 ? getString(R.string.print_jobs_all_plates, r.plateLabel()) + "\n" : "")
                .append(r.optionsSummary()).append('\n')
                .append(getString(R.string.print_jobs_usage, Numbers.formatQuantity(q.gramsPerPiece()),
                        Numbers.formatQuantity(q.hoursPerPiece()))).append('\n')
                .append(q.readyInDays() == null ? "" : getString(R.string.print_jobs_ready, q.readyInDays())).append("\n\n")
                .append(getString(R.string.print_jobs_cost_material, Numbers.formatMoney(q.materialCost()))).append('\n')
                .append(getString(R.string.print_jobs_cost_energy, Numbers.formatMoney(q.energyCost()))).append('\n')
                .append(getString(R.string.print_jobs_cost_machine, Numbers.formatMoney(q.machineCost()))).append('\n')
                .append(getString(R.string.print_jobs_cost_labour, Numbers.formatMoney(q.labourCost()))).append('\n')
                .append(getString(R.string.print_jobs_cost_margin, Numbers.formatMoney(q.margin()))).append('\n')
                .append(getString(R.string.print_jobs_cost_shipping, Numbers.formatMoney(r.shippingPrice()))).append('\n')
                .append(getString(R.string.print_jobs_cost_total, Numbers.formatMoney(r.total())))
                .append('\n').append(getString(r.paid() ? R.string.print_jobs_paid : R.string.print_jobs_unpaid));
        if (r.hasRefunds()) {
            text.append('\n').append(getString(R.string.refund_done, Numbers.formatMoney(r.refundedAmount())));
        }
        if (q.minimumApplied()) {
            text.append('\n').append(getString(R.string.print_jobs_minimum));
        }
        if (r.notes() != null) {
            text.append("\n\n").append(getString(R.string.print_jobs_customer_notes, r.notes()));
        }
        if (r.staffNote() != null) {
            text.append("\n\n").append(getString(R.string.print_jobs_staff_note, r.staffNote()));
        }
        return text.toString();
    }
}
