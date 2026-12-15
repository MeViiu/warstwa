package pl.warstwa.app.ui.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import pl.warstwa.app.R;
import pl.warstwa.app.data.remote.dto.SalesReportDto;

/**
 * Wykres słupkowy sprzedaży dzień po dniu: nad osią sklep i druk z pliku (jeden na drugim),
 * pod osią zwroty. Skala wspólna dla wpłat i zwrotów, żeby słupki dało się porównać.
 */
public final class SalesChartView extends View {

    /** Część wysokości przeznaczona na wpłaty; reszta pod osią na zwroty. */
    private static final float SALES_SHARE = 0.78f;
    private static final float GAP = 0.2f;

    private final Paint shopPaint = paint(R.color.brand_orange);
    private final Paint printPaint = paint(R.color.brand_blue);
    private final Paint refundPaint = paint(R.color.status_bad);
    private final Paint axisPaint = paint(R.color.muted);
    private List<SalesReportDto.Day> days = Collections.emptyList();

    public SalesChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        axisPaint.setStrokeWidth(getResources().getDisplayMetrics().density);
    }

    public void setDays(List<SalesReportDto.Day> newDays) {
        days = newDays == null ? Collections.emptyList() : newDays;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth() - getPaddingLeft() - getPaddingRight();
        float height = getHeight() - getPaddingTop() - getPaddingBottom();
        float axis = getPaddingTop() + height * SALES_SHARE;
        canvas.drawLine(getPaddingLeft(), axis, getPaddingLeft() + width, axis, axisPaint);
        double max = maxValue();
        if (days.isEmpty() || max <= 0) {
            return;
        }
        float slot = width / days.size();
        float bar = slot * (1 - GAP);
        float salesScale = (float) (height * SALES_SHARE / max);
        float refundScale = (float) (height * (1 - SALES_SHARE) / max);
        for (int i = 0; i < days.size(); i++) {
            SalesReportDto.Day day = days.get(i);
            float left = getPaddingLeft() + i * slot + (slot - bar) / 2;
            float shopTop = axis - value(day.shop()) * salesScale;
            float printTop = shopTop - value(day.print()) * salesScale;
            canvas.drawRect(left, shopTop, left + bar, axis, shopPaint);
            canvas.drawRect(left, printTop, left + bar, shopTop, printPaint);
            canvas.drawRect(left, axis, left + bar, axis + value(day.refunds()) * refundScale, refundPaint);
        }
    }

    private double maxValue() {
        double max = 0;
        for (SalesReportDto.Day day : days) {
            max = Math.max(max, Math.max(value(day.shop()) + value(day.print()), value(day.refunds())));
        }
        return max;
    }

    private static float value(BigDecimal amount) {
        return amount == null ? 0f : amount.floatValue();
    }

    private Paint paint(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ContextCompat.getColor(getContext(), color));
        return paint;
    }
}
