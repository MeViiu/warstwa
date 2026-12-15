package pl.warstwa.app.ui.employees;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.Consumer;

import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.databinding.ItemEmployeeBinding;

final class EmployeeAdapter extends ListAdapter<EmployeeDto, EmployeeAdapter.Holder> {

    private static final DiffUtil.ItemCallback<EmployeeDto> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull EmployeeDto oldItem, @NonNull EmployeeDto newItem) {
            return oldItem.id() == newItem.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull EmployeeDto oldItem, @NonNull EmployeeDto newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Consumer<EmployeeDto> onClick;

    EmployeeAdapter(Consumer<EmployeeDto> onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemEmployeeBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        EmployeeDto employee = getItem(position);
        ItemEmployeeBinding binding = holder.binding;
        binding.textFullName.setText(employee.fullName());
        binding.textDetails.setText(employee.username() + " · " + employee.staffRole().displayName());
        binding.textInactive.setVisibility(employee.active() ? View.GONE : View.VISIBLE);
        binding.getRoot().setOnClickListener(view -> onClick.accept(employee));
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final ItemEmployeeBinding binding;

        Holder(ItemEmployeeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
