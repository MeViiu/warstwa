package pl.warstwa.app.ui.dashboard;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

/**
 * Pulpit pracownika: dzisiejsza sprzedaż, zamówienia do zrobienia, drukarki i alerty.
 * Odświeża się automatycznie co 30 s, dopóki ekran jest na wierzchu.
 */
public final class DashboardFragment extends BaseFragment<FragmentDashboardBinding> {

    private static final long POLL_INTERVAL_MS = 30_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private DashboardViewModel viewModel;
    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            viewModel.refresh();
            handler.postDelayed(this, POLL_INTERVAL_MS);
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
        observeMessages(viewModel.messages());
        binding().swipeRefresh.setOnRefreshListener(viewModel::refresh);
        viewModel.busy().observe(getViewLifecycleOwner(), binding().swipeRefresh::setRefreshing);
        viewModel.dashboard().observe(getViewLifecycleOwner(), this::show);
    }

    @Override
    public void onStart() {
        super.onStart();
        handler.removeCallbacks(pollTask);
        pollTask.run();
    }

    @Override
    public void onStop() {
        handler.removeCallbacks(pollTask);
        super.onStop();
    }

    private void show(DashboardDto data) {
        binding().textSales.setText(Numbers.formatMoney(data.salesToday()) + " zł");
        binding().textOrders.setText(String.valueOf(data.ordersToHandle()));
        binding().textPrinters.setText(getString(R.string.dashboard_printers_value,
                data.printersRunning(), data.printersTotal()));
        binding().textLowMaterials.setText(String.valueOf(data.lowMaterials()));

        binding().containerAlerts.removeAllViews();
        if (data.safeAlerts().isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.dashboard_no_alerts);
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
            binding().containerAlerts.addView(empty);
            return;
        }
        for (DashboardDto.Alert alert : data.safeAlerts()) {
            binding().containerAlerts.addView(alertRow(alert));
        }
    }

    private View alertRow(DashboardDto.Alert alert) {
        float density = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, (int) (8 * density), 0, (int) (8 * density));

        View dot = new View(requireContext());
        int size = (int) (10 * density);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(size, size);
        dotParams.setMargins(0, (int) (6 * density), (int) (10 * density), 0);
        dot.setLayoutParams(dotParams);
        dot.setBackgroundResource(R.drawable.bg_dot);
        dot.getBackground().setTint(ContextCompat.getColor(requireContext(),
                "CRITICAL".equals(alert.severity()) ? R.color.status_bad : R.color.status_warn));

        TextView text = new TextView(requireContext());
        text.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        text.setText(alert.message());
        row.addView(dot);
        row.addView(text);
        return row;
    }
}