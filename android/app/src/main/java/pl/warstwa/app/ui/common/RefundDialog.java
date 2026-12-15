package pl.warstwa.app.ui.common;

import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.util.function.Predicate;

import pl.warstwa.app.R;
import pl.warstwa.app.databinding.DialogRefundBinding;
import pl.warstwa.app.domain.Numbers;
import pl.warstwa.app.domain.RefundForm;

/**
 * Wspólne okno zwrotu dla zamówień i zleceń druku. Kwota jest podpowiedziana (całość, która została),
 * a okno zamyka się dopiero, gdy formularz przejdzie sprawdzenie.
 */
public final class RefundDialog {

    private RefundDialog() {
    }

    /**
     * @param cancelLabel opis pola „anuluj też…”; null, gdy anulowanie nie jest już możliwe
     * @param submit      dostaje formularz; zwraca true, gdy był poprawny i poszedł do serwera
     */
    public static void show(Context context, String title, BigDecimal refundable, String cancelLabel,
                            Predicate<RefundForm> submit) {
        DialogRefundBinding form = DialogRefundBinding.inflate(LayoutInflater.from(context));
        form.textRefundLeft.setText(context.getString(R.string.refund_left, Numbers.formatMoney(refundable)));
        form.editRefundAmount.setText(refundable.toPlainString().replace('.', ','));
        form.checkRefundCancel.setVisibility(cancelLabel == null ? View.GONE : View.VISIBLE);
        form.checkRefundCancel.setText(cancelLabel);
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(form.getRoot())
                .setPositiveButton(R.string.refund_confirm, null)
                .setNegativeButton(R.string.form_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(click -> {
            RefundForm values = new RefundForm(String.valueOf(form.editRefundAmount.getText()),
                    String.valueOf(form.editRefundReason.getText()),
                    cancelLabel != null && form.checkRefundCancel.isChecked(), refundable);
            if (submit.test(values)) {
                dialog.dismiss();
            }
        }));
        dialog.show();
    }
}
