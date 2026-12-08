package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Big circular countdown: prayer name, its time, and how long is left. */
public class CountdownRing extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progress = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private String name = "";
    private String time = "--:--";
    private String countdown = "";
    private float fraction = 0f;
    private boolean compact = false;

    public CountdownRing(Context context) {
        super(context);
        float d = getResources().getDisplayMetrics().density;

        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(10 * d);
        track.setColor(Ui.BORDER);

        progress.setStyle(Paint.Style.STROKE);
        progress.setStrokeWidth(10 * d);
        progress.setStrokeCap(Paint.Cap.ROUND);
        progress.setColor(Ui.GOLD);

        dot.setColor(Ui.GOLD_DEEP);

        namePaint.setTextAlign(Paint.Align.CENTER);
        namePaint.setColor(Ui.MUTED);
        namePaint.setTextSize(15 * d);
        namePaint.setTypeface(Ui.body(context));

        timePaint.setTextAlign(Paint.Align.CENTER);
        timePaint.setColor(Ui.TEXT);
        timePaint.setTextSize(42 * d);
        timePaint.setTypeface(Ui.numbers(context));

        cdPaint.setTextAlign(Paint.Align.CENTER);
        cdPaint.setColor(Ui.GREEN);
        cdPaint.setTextSize(16 * d);
        cdPaint.setTypeface(Ui.numbers(context));
    }

    /** الوضع الصغير: دايرة صغيرة جوه كارت الرئيسية، وبس العد التنازلي اللي جواها. */
    public void setCompact(boolean c) {
        compact = c;
        invalidate();
    }

    public void setData(String name, String time, String countdown, float fraction) {
        this.name = Ui.arabicDigits(name);
        this.time = Ui.arabicDigits(time);
        this.countdown = Ui.arabicDigits(countdown);
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float d = getResources().getDisplayMetrics().density;
        float stroke = (compact ? 5.5f : 10f) * d;
        float radius = Math.min(w, h) / 2f - stroke;
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius);
        track.setStrokeWidth(stroke);
        progress.setStrokeWidth(stroke);

        canvas.drawArc(oval, 0f, 360f, false, track);
        canvas.drawArc(oval, -90f, 360f * fraction, false, progress);

        if (compact) {
            namePaint.setTextSize(11 * d);
            cdPaint.setTextSize(17 * d);
            canvas.drawText(countdown, cx, cy + 3 * d, cdPaint);
            canvas.drawText("فاضل", cx, cy + 26 * d, namePaint);
        } else {
            namePaint.setTextSize(15 * d);
            cdPaint.setTextSize(16 * d);
            canvas.drawText(name, cx, cy - 26 * d, namePaint);
            canvas.drawText(time, cx, cy + 18 * d, timePaint);
            canvas.drawText(countdown, cx, cy + 48 * d, cdPaint);
        }
    }
}
