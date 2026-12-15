package pl.warstwa.app.ui.printers;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.FragmentListBinding;
import pl.warstwa.app.ui.common.BaseFragment;

/** Stan drukarek Bambu Lab, odświeżany co 15 sekund, dopóki ekran jest widoczny. */
public final class PrintersFragment extends BaseFragment<FragmentListBinding> {

    private static final long REFRESH_INTERVAL_MS = 15_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PrintersViewModel viewModel;
    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            viewModel.refresh();
            handler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Override
    protected FragmentListBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentListBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(PrintersViewModel.class);
        PrinterAdapter adapter = new PrinterAdapter();
        setUpList(binding(), adapter, R.string.printers_empty, viewModel, viewModel::refresh);
        viewModel.printers().observe(getViewLifecycleOwner(), printers -> {
            adapter.submitList(printers);
            showEmpty(binding(), printers.isEmpty());
        });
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
}
