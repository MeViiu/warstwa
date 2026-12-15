package pl.warstwa.app.ui.printjobs;

import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.LinkedHashMap;
import java.util.Map;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.FragmentPricingBinding;
import pl.warstwa.app.domain.PricingForm;
import pl.warstwa.app.ui.common.BaseFragment;

/** Cennik druku z plików klientów. Pola powstają z opisu w {@link PricingForm#FIELDS}. */
public final class PricingFragment extends BaseFragment<FragmentPricingBinding> {

    private final Map<String, TextInputEditText> inputs = new LinkedHashMap<>();
    private PricingViewModel viewModel;

    @Override
    protected FragmentPricingBinding inflate(LayoutInflater inflater, ViewGroup container) {
        return FragmentPricingBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = viewModel(PricingViewModel.class);
        buildFields();
        observeMessages(viewModel.messages());
        viewModel.busy().observe(getViewLifecycleOwner(), busy -> binding().buttonSavePricing.setEnabled(!busy));
        viewModel.form().observe(getViewLifecycleOwner(), form -> inputs.forEach((key, input) -> input.setText(form.value(key))));
        binding().buttonSavePricing.setOnClickListener(button -> {
            Map<String, String> values = new LinkedHashMap<>();
            inputs.forEach((key, input) -> values.put(key, input.getText() == null ? "" : input.getText().toString()));
            viewModel.save(new PricingForm(values));
        });
        viewModel.load();
    }

    private void buildFields() {
        inputs.clear();
        String section = null;
        for (PricingForm.Field field : PricingForm.FIELDS) {
            if (!field.section().equals(section)) {
                section = field.section();
                TextView header = new TextView(requireContext());
                header.setText(section);
                header.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleSmall);
                header.setPadding(0, dp(16), 0, dp(4));
                binding().pricingFields.addView(header);
            }
            TextInputLayout layout = new TextInputLayout(requireContext());
            layout.setHint(field.label());
            TextInputEditText input = new TextInputEditText(layout.getContext());
            input.setInputType(field.kind() == PricingForm.Kind.INTEGER
                    ? InputType.TYPE_CLASS_NUMBER
                    : InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            if (field.kind() != PricingForm.Kind.INTEGER) {
                // Telefon z angielskim układem nie ma przecinka na klawiaturze liczbowej: przyjmujemy oba separatory.
                input.setKeyListener(DigitsKeyListener.getInstance("0123456789,."));
            }
            layout.addView(input);
            binding().pricingFields.addView(layout);
            inputs.put(field.key(), input);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
