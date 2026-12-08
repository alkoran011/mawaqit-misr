package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** أيقونات شريط الأقسام الصغير: مرسومة بالإيد، بنفس ستايل التطبيق، من غير صور. */
public class MiniIcon extends View {

    public static final int BEADS = 0, STAR = 1, HEART = 2, CHECK = 3, BOOK = 4, MORE = 5;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int kind;

    public MiniIcon(Context c, int kind) {
        super(c);
        this.kind = kind;
        p.setColor(Ui.GOLD_DEEP);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * c.getResources().getDisplayMetrics().density);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - p.getStrokeWidth();
        if (r <= 0) return;
        if (kind == BEADS) {
            canvas.drawCircle(cx, cy, r * 0.70f, p);
            for (int i = 0; i < 8; i++) {
                double a = Math.toRadians(i * 45);
                canvas.drawCircle(cx + (float) (r * 0.70f * Math.cos(a)),
                        cy + (float) (r * 0.70f * Math.sin(a)), p.getStrokeWidth() * 1.2f, p);
            }
        } else if (kind == STAR) {
            Path path = new Path();
            for (int i = 0; i < 16; i++) {
                double a = Math.toRadians(i * 22.5 - 90);
                float rr = i % 2 == 0 ? r : r * 0.44f;
                float x = cx + (float) (rr * Math.cos(a)), y = cy + (float) (rr * Math.sin(a));
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.close();
            canvas.drawPath(path, p);
        } else if (kind == HEART) {
            Path path = new Path();
            path.moveTo(cx, cy + r * 0.85f);
            path.cubicTo(cx - r * 1.45f, cy - r * 0.25f, cx - r * 0.55f, cy - r * 1.15f, cx, cy - r * 0.35f);
            path.cubicTo(cx + r * 0.55f, cy - r * 1.15f, cx + r * 1.45f, cy - r * 0.25f, cx, cy + r * 0.85f);
            canvas.drawPath(path, p);
        } else if (kind == CHECK) {
            canvas.drawRoundRect(cx - r, cy - r, cx + r, cy + r, r * 0.35f, r * 0.35f, p);
            Path path = new Path();
            path.moveTo(cx - r * 0.45f, cy + r * 0.02f);
            path.lineTo(cx - r * 0.08f, cy + r * 0.45f);
            path.lineTo(cx + r * 0.50f, cy - r * 0.42f);
            canvas.drawPath(path, p);
        } else if (kind == MORE) {
            for (int i = -1; i <= 1; i++) {
                canvas.drawCircle(cx + i * r * 0.62f, cy, r * 0.20f, p);
            }
        } else {
            Path path = new Path();
            path.moveTo(cx - r, cy - r * 0.55f);
            path.quadTo(cx - r * 0.50f, cy - r * 0.80f, cx, cy - r * 0.30f);
            path.quadTo(cx + r * 0.50f, cy - r * 0.80f, cx + r, cy - r * 0.55f);
            path.lineTo(cx + r, cy + r * 0.55f);
            path.quadTo(cx + r * 0.50f, cy + r * 0.30f, cx, cy + r * 0.80f);
            path.quadTo(cx - r * 0.50f, cy + r * 0.30f, cx - r, cy + r * 0.55f);
            path.close();
            canvas.drawPath(path, p);
            canvas.drawLine(cx, cy - r * 0.30f, cx, cy + r * 0.80f, p);
        }
    }
}
