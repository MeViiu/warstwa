package pl.warstwa.app.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Proste wiersze do kart szczegółów: opis po lewej, wartość (kwota, data) po prawej czcionką o stałej szerokości. */
public final class Rows {

    private Rows() {
    }

    public static LinearLayout row(Context context, String left, String right) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView leftText = text(context, left);
        leftText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView rightText = text(context, right);
        rightText.setTypeface(Typeface.MONOSPACE);
        row.addView(leftText);
        row.addView(rightText);
        return row;
    }

    public static TextView text(Context context, String value) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setPadding(0, 4, 0, 4);
        return view;
    }
}
