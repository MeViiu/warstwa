package pl.warstwa.app.ui.dashboard;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.databinding.FragmentDashboardBinding;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.ui.common.BaseFragment;

/** Pulpit: najważniejsze liczby i lista spraw wymagających uwagi, odświeżane co 30 sekund. */
public final class DashboardFragment extends BaseFragment<FragmentDashboardBinding> {

    private static final long REFRESH_INTERVAL_MS = 30_000;
    private static final int DOT_SIZE_DP = 10;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private DashboardViewModel viewModel;
    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            viewModel.refresh();
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Override
    protected FragmentDashboardBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentDashboardBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(DashboardViewModel.class);
        binding().swipeRefresh.setOnRefreshListener(viewModel::refresh);
        viewModel.busy().observe(getViewLifecycleOwner(), binding().swipeRefresh::setRefreshing);
        observeMessages(viewModel.messages());
        viewModel.dashboard().observe(getViewLifecycleOwner(), this::show);
    }

    @Override
    public void onResume() {
        super.onResume();
        handler.post(poll);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(poll);
    }

    private void show(DashboardDto dashboard) {
        FragmentDashboardBinding binding = binding();
        showValue(binding.cardSales, binding.textSales,
                dashboard.salesToday() == null ? null : Numbers.formatMoney(dashboard.salesToday()) + " zł");
        showValue(binding.cardOrders, binding.textOrders,
                dashboard.ordersToHandle() == null ? null : String.valueOf(dashboard.ordersToHandle()));
        showValue(binding.cardPrinters, binding.textPrinters, dashboard.printersTotal() == null ? null
                : getString(R.string.dashboard_printers_value, dashboard.printersRunning(), dashboard.printersTotal()));
        showValue(binding.cardMaterials, binding.textLowMaterials,
                dashboard.lowMaterials() == null ? null : String.valueOf(dashboard.lowMaterials()));

        binding.containerAlerts.removeAllViews();
        if (dashboard.safeAlerts().isEmpty()) {
            binding.containerAlerts.addView(alertRow(requireContext(), getString(R.string.dashboard_no_alerts), R.color.status_ok));
        }
        for (DashboardDto.Alert alert : dashboard.safeAlerts()) {
            binding.containerAlerts.addView(alertRow(requireContext(), alert.message(), severityColor(alert.severity())));
        }
    }

    /** Karta znika, gdy rola nie ma dostępu do tej liczby (serwer przysyła null). */
    private static void showValue(View card, TextView value, String text) {
        card.setVisibility(text == null ? View.GONE : View.VISIBLE);
        value.setText(text);
    }

    private static int severityColor(String severity) {
        return switch (severity == null ? "" : severity) {
            case "CRITICAL" -> R.color.status_bad;
            case "WARNING" -> R.color.status_warn;
            default -> R.color.brand_blue;
        };
    }

    private static LinearLayout alertRow(Context context, String message, int colorRes) {
        float density = context.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int padding = Math.round(6 * density);
        row.setPadding(padding, padding, padding, padding);

        View dot = new View(context);
        int size = Math.round(DOT_SIZE_DP * density);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(size, size);
        dotParams.setMarginEnd(Math.round(10 * density));
        dot.setLayoutParams(dotParams);
        dot.setBackgroundResource(R.drawable.bg_dot);
        dot.getBackground().mutate().setTint(ContextCompat.getColor(context, colorRes));

        TextView text = new TextView(context);
        text.setText(message);
        row.addView(dot);
        row.addView(text);
        return row;
    }
}
