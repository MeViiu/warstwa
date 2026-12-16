package pl.warstwa.app.ui.common;

import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.function.Consumer;

import pl.warstwa.app.R;
import pl.warstwa.app.domain.Numbers;

/** Proste okna dialogowe używane na kilku ekranach. */
public final class Dialogs {

    private static final int PADDING_DP = 24;
    private static final String DECIMAL_CHARACTERS = "0123456789,.";

    private Dialogs() {
    }

    /** Pyta o dodatnią liczbę; przy {@code wholeNumbers} tylko o liczbę całkowitą. */
    public static void askAmount(Context context, String title, String hint, boolean wholeNumbers,
                                 Consumer<BigDecimal> onAmount) {
        EditText input = new EditText(context);
        input.setHint(hint);
        if (wholeNumbers) {
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
        } else {
            // Klawiatura numeryczna, ale z przecinkiem i kropką niezależnie od języka telefonu.
            input.setKeyListener(DigitsKeyListener.getInstance(DECIMAL_CHARACTERS));
            input.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        }
        FrameLayout container = new FrameLayout(context);
        int padding = Math.round(PADDING_DP * context.getResources().getDisplayMetrics().density);
        container.setPadding(padding, 0, padding, 0);
        container.addView(input);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(container)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            BigDecimal amount = Numbers.parseDecimal(input.getText().toString());
            boolean invalid = amount == null || amount.signum() <= 0
                    || (wholeNumbers && amount.stripTrailingZeros().scale() > 0);
            if (invalid) {
                input.setError(context.getString(R.string.amount_invalid));
                return;
            }
            onAmount.accept(amount);
            dialog.dismiss();
        }));
        dialog.show();
    }

    public static void confirm(Context context, String title, String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> onConfirm.run())
                .setNegativeButton(R.string.form_cancel, null)
                .show();
    }
}
