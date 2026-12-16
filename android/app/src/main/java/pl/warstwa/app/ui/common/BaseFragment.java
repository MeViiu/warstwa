package pl.warstwa.app.ui.common;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import com.google.android.material.snackbar.Snackbar;

import pl.warstwa.app.common.Event;
import pl.warstwa.app.common.UiMessage;
import pl.warstwa.app.data.session.SessionManager;
import pl.warstwa.app.data.session.StaffRole;
import pl.warstwa.app.databinding.FragmentListBinding;

/** Wspólna obsługa widoku: ViewBinding, ViewModel, komunikaty i lista z odświeżaniem. */
public abstract class BaseFragment<B extends ViewBinding> extends Fragment {

    private B binding;

    protected abstract B inflate(LayoutInflater inflater, ViewGroup container);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = inflate(inflater, container);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    protected B binding() {
        return binding;
    }

    protected <T extends ViewModel> T viewModel(Class<T> type) {
        return new ViewModelProvider(this, ViewModelFactory.getInstance(requireActivity().getApplication())).get(type);
    }

    protected StaffRole role() {
        return SessionManager.getInstance(requireContext()).role();
    }

    protected void setUpList(FragmentListBinding list, RecyclerView.Adapter<?> adapter, int emptyText,
                             BaseViewModel viewModel, Runnable onRefresh) {
        list.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.recycler.setAdapter(adapter);
        list.textEmpty.setText(emptyText);
        list.swipeRefresh.setOnRefreshListener(onRefresh::run);
        viewModel.busy().observe(getViewLifecycleOwner(), list.swipeRefresh::setRefreshing);
        observeMessages(viewModel.messages());
    }

    protected static void showEmpty(FragmentListBinding list, boolean empty) {
        list.textEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    protected void observeMessages(LiveData<Event<UiMessage>> messages) {
        messages.observe(getViewLifecycleOwner(), event -> {
            UiMessage message = event.getContentIfNotHandled();
            if (message != null) {
                showMessage(message.resolve(requireContext()));
            }
        });
    }

    protected void showMessage(String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        }
    }
}