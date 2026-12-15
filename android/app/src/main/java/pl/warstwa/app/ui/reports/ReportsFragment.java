package pl.warstwa.app.ui.reports;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.google.android.material.chip.Chip;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.SalesReportDto;
import pl.warstwa.app.databinding.FragmentReportsBinding;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.ReportPeriod;
import pl.warstwa.app.ui.common.BaseFragment;
import pl.warstwa.app.ui.common.Rows;

/** Raport sprzedaży: obroty na czysto, wykres dni, najlepsze produkty, kody rabatowe, płatności i eksport CSV. */
public final class ReportsFragment extends BaseFragment<FragmentReportsBinding> {

    private ReportsViewModel viewModel;

    @Override
    protected FragmentReportsBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentReportsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(ReportsViewModel.class);
        viewModel.busy().observe(getViewLifecycleOwner(),
                busy -> binding().progress.setVisibility(busy ? View.VISIBLE : View.GONE));
        observeMessages(viewModel.messages());
        addPeriodChips();
        viewModel.report().observe(getViewLifecycleOwner(), this::show);
        viewModel.exported().observe(getViewLifecycleOwner(), event -> {
            File file = event.getContentIfNotHandled();
            if (file != null) {
                share(file);
            }
        });
        binding().buttonExport.setOnClickListener(button -> viewModel.exportCsv());
        viewModel.refresh();
    }

    private void addPeriodChips() {
        ReportPeriod selected = viewModel.period().getValue();
        for (ReportPeriod period : ReportPeriod.values()) {
            Chip chip = new Chip(requireContext());
            chip.setText(period.label());
            chip.setCheckable(true);
            chip.setChecked(period == selected);
            chip.setOnClickListener(clicked -> {
                chip.setChecked(true);
                viewModel.select(period);
            });
            binding().chipGroupPeriod.addView(chip);
        }
    }

    private void show(SalesReportDto report) {
        Context context = requireContext();
        FragmentReportsBinding binding = binding();
        SalesReportDto.Totals totals = report.totals();
        binding.textPeriod.setText(getString(R.string.reports_period, LocalDate.parse(report.from()),
                LocalDate.parse(report.to())));
        binding.textNet.setText(money(totals.net()));
        binding.containerTotals.removeAllViews();
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_gross), money(totals.gross())));
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_refunds, totals.refundCount()),
                "-" + money(totals.refunds())));
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_orders, totals.shopCount()),
                money(totals.shop())));
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_prints, totals.printCount()),
                money(totals.print())));
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_average), money(totals.average())));
        binding.containerTotals.addView(Rows.row(context, getString(R.string.reports_discounts), money(totals.discounts())));

        binding.chart.setDays(report.safeDays());
        binding.chart.setContentDescription(getString(R.string.reports_chart_description, money(totals.gross()),
                money(totals.refunds())));

        fill(binding.containerTop, report.safeTopProducts(), product -> Rows.row(context,
                getString(R.string.reports_product_line, product.name(), product.quantity()), money(product.value())));
        fill(binding.containerCodes, report.safeDiscountCodes(), code -> Rows.row(context,
                getString(R.string.reports_code_line, code.code(), code.uses(), money(code.discount())),
                money(code.revenue())));
        fill(binding.containerMethods, report.safeMethods(), method -> Rows.row(context,
                getString(method.online() ? R.string.reports_online : R.string.reports_manual, method.payments(),
                        method.refunds()),
                money(method.paid())));
    }

    private <T> void fill(LinearLayout container, List<T> items, java.util.function.Function<T, View> row) {
        container.removeAllViews();
        if (items.isEmpty()) {
            container.addView(Rows.text(requireContext(), getString(R.string.reports_empty_list)));
        }
        items.forEach(item -> container.addView(row.apply(item)));
    }

    /** Plik z prywatnego katalogu aplikacji udostępniony tylko wybranej aplikacji, na czas otwarcia. */
    private void share(File file) {
        Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".photos", file);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/csv")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, file.getName())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(send, getString(R.string.reports_share)));
        } catch (ActivityNotFoundException e) {
            showMessage(getString(R.string.reports_share_unavailable));
        }
    }

    private static String money(BigDecimal value) {
        return Numbers.formatMoney(value) + " zł";
    }
}
