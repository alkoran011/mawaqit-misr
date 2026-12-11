package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** أيقونات شبكة الرئيسية: مرسومة بالإيد بنفس ستايل التطبيق، من غير صور ولا خطوط أيقونات. */
public class MiniIcon extends android.widget.ImageView {

    public static final int BEADS = 0, STAR = 1, HEART = 2, CHECK = 3, IMAGE = 4,
            COIN = 5, BOOK = 6, HADITH = 7, STORIES = 8, MUTTON = 9,
            CALENDAR = 10, QURANDUA = 11, SALAWAT = 12, INFO = 13, CHAT = 14, TAFSIR = 15,
            BOOKMARK = 16;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final int kind;

    public MiniIcon(Context c, int kind) {
        super(c);
        this.kind = kind;
        float stroke = 1.5f * c.getResources().getDisplayMetrics().density;
        p.setColor(Ui.GOLD_DEEP);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        dot.setColor(Ui.GOLD_DEEP);
        dot.setStyle(Paint.Style.FILL);
    }

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f - p.getStrokeWidth();
        if (r <= 0) return;
        path.reset();
        switch (kind) {
            case BEADS:
                canvas.drawCircle(cx, cy, r * 0.70f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    canvas.drawCircle(cx + (float) (r * 0.70f * Math.cos(a)),
                            cy + (float) (r * 0.70f * Math.sin(a)), p.getStrokeWidth() * 1.2f, p);
                }
                break;
            case STAR:
                for (int i = 0; i < 16; i++) {
                    double a = Math.toRadians(i * 22.5 - 90);
                    float rr = i % 2 == 0 ? r : r * 0.44f;
                    float x = cx + (float) (rr * Math.cos(a)), y = cy + (float) (rr * Math.sin(a));
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                path.close();
                canvas.drawPath(path, p);
                break;
            case HEART:
                path.moveTo(cx, cy + r * 0.85f);
                path.cubicTo(cx - r * 1.45f, cy - r * 0.25f, cx - r * 0.55f, cy - r * 1.15f, cx, cy - r * 0.35f);
                path.cubicTo(cx + r * 0.55f, cy - r * 1.15f, cx + r * 1.45f, cy - r * 0.25f, cx, cy + r * 0.85f);
                canvas.drawPath(path, p);
                break;
            case CHECK:
                rect.set(cx - r, cy - r, cx + r, cy + r);
                canvas.drawRoundRect(rect, r * 0.35f, r * 0.35f, p);
                path.moveTo(cx - r * 0.45f, cy + r * 0.02f);
                path.lineTo(cx - r * 0.08f, cy + r * 0.45f);
                path.lineTo(cx + r * 0.50f, cy - r * 0.42f);
                canvas.drawPath(path, p);
                break;
            case IMAGE:
                rect.set(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.8f);
                canvas.drawRoundRect(rect, r * 0.25f, r * 0.25f, p);
                canvas.drawCircle(cx - r * 0.4f, cy - r * 0.35f, r * 0.14f, p);
                path.moveTo(cx - r * 0.85f, cy + r * 0.6f);
                path.lineTo(cx - r * 0.15f, cy - r * 0.05f);
                path.lineTo(cx + r * 0.25f, cy + r * 0.35f);
                path.lineTo(cx + r * 0.55f, cy + r * 0.1f);
                path.lineTo(cx + r * 0.85f, cy + r * 0.6f);
                canvas.drawPath(path, p);
                break;
            case COIN:
                canvas.drawCircle(cx, cy, r * 0.82f, p);
                canvas.drawCircle(cx - r * 0.28f, cy - r * 0.28f, r * 0.14f, p);
                canvas.drawCircle(cx + r * 0.28f, cy + r * 0.28f, r * 0.14f, p);
                canvas.drawLine(cx + r * 0.30f, cy - r * 0.42f, cx - r * 0.30f, cy + r * 0.42f, p);
                break;
            case BOOK:
                path.moveTo(cx - r, cy - r * 0.55f);
                path.lineTo(cx, cy - r * 0.30f);
                path.lineTo(cx + r, cy - r * 0.55f);
                path.lineTo(cx + r, cy + r * 0.60f);
                path.lineTo(cx, cy + r * 0.85f);
                path.lineTo(cx - r, cy + r * 0.60f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx, cy - r * 0.30f, cx, cy + r * 0.85f, p);
                break;
            case BOOKMARK:
                // علامة حفظ: شريط مدبّب من تحت زي فاصل الكتاب
                path.moveTo(cx - r * 0.55f, cy - r);
                path.lineTo(cx + r * 0.55f, cy - r);
                path.lineTo(cx + r * 0.55f, cy + r);
                path.lineTo(cx, cy + r * 0.35f);
                path.lineTo(cx - r * 0.55f, cy + r);
                path.close();
                canvas.drawPath(path, p);
                break;
            case TAFSIR:
                // مصحف مفتوح وعليه سطور: التفسير جنب النص
                path.moveTo(cx - r, cy - r * 0.55f);
                path.lineTo(cx, cy - r * 0.30f);
                path.lineTo(cx + r, cy - r * 0.55f);
                path.lineTo(cx + r, cy + r * 0.60f);
                path.lineTo(cx, cy + r * 0.85f);
                path.lineTo(cx - r, cy + r * 0.60f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawLine(cx, cy - r * 0.30f, cx, cy + r * 0.85f, p);
                canvas.drawLine(cx - r * 0.62f, cy - r * 0.05f, cx - r * 0.20f, cy + r * 0.08f, p);
                canvas.drawLine(cx + r * 0.20f, cy + r * 0.08f, cx + r * 0.62f, cy - r * 0.05f, p);
                canvas.drawLine(cx - r * 0.62f, cy + r * 0.30f, cx - r * 0.20f, cy + r * 0.43f, p);
                canvas.drawLine(cx + r * 0.20f, cy + r * 0.43f, cx + r * 0.62f, cy + r * 0.30f, p);
                break;
            case HADITH:
                rect.set(cx - r * 0.85f, cy - r, cx + r * 0.85f, cy + r);
                canvas.drawRoundRect(rect, r * 0.2f, r * 0.2f, p);
                canvas.drawLine(cx - r * 0.55f, cy - r * 0.45f, cx + r * 0.40f, cy - r * 0.45f, p);
                canvas.drawLine(cx - r * 0.55f, cy - r * 0.05f, cx + r * 0.40f, cy - r * 0.05f, p);
                canvas.drawLine(cx - r * 0.55f, cy + r * 0.35f, cx + r * 0.10f, cy + r * 0.35f, p);
                break;
            case STORIES:
                canvas.drawCircle(cx, cy, r * 0.85f, p);
                path.moveTo(cx - r * 0.30f, cy + r * 0.35f);
                path.lineTo(cx - r * 0.10f, cy - r * 0.35f);
                path.lineTo(cx + r * 0.30f, cy + r * 0.35f);
                canvas.drawPath(path, p);
                break;
            case MUTTON:
                for (int k = -1; k <= 1; k++) {
                    canvas.drawLine(cx - r * 0.85f, cy + k * r * 0.42f, cx + r * 0.85f, cy + k * r * 0.42f, p);
                }
                break;
            case CALENDAR:
                rect.set(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.85f);
                canvas.drawRoundRect(rect, r * 0.2f, r * 0.2f, p);
                canvas.drawLine(cx - r, cy - r * 0.25f, cx + r, cy - r * 0.25f, p);
                canvas.drawLine(cx - r * 0.40f, cy - r * 0.75f, cx - r * 0.40f, cy - r * 1.05f, p);
                canvas.drawLine(cx + r * 0.15f, cy - r * 0.75f, cx + r * 0.15f, cy - r * 1.05f, p);
                canvas.drawLine(cx + r * 0.55f, cy - r * 0.75f, cx + r * 0.55f, cy - r * 1.05f, p);
                break;
            case QURANDUA:
                path.moveTo(cx - r, cy - r * 0.45f);
                path.lineTo(cx, cy - r * 0.20f);
                path.lineTo(cx + r, cy - r * 0.45f);
                path.lineTo(cx + r, cy + r * 0.50f);
                path.lineTo(cx, cy + r * 0.80f);
                path.lineTo(cx - r, cy + r * 0.50f);
                path.close();
                canvas.drawPath(path, p);
                canvas.drawCircle(cx, cy + r * 0.10f, r * 0.15f, p);
                break;
            case SALAWAT:
                canvas.drawCircle(cx, cy + r * 0.05f, r * 0.34f, p);
                canvas.drawCircle(cx, cy + r * 0.05f, r * 0.66f, p);
                canvas.drawLine(cx, cy - r * 0.95f, cx, cy - r * 0.40f, p);
                canvas.drawCircle(cx, cy - r * 1.02f, p.getStrokeWidth() * 0.9f, dot);
                break;
            case INFO:
                canvas.drawCircle(cx, cy, r * 0.9f, p);
                canvas.drawCircle(cx, cy - r * 0.40f, p.getStrokeWidth() * 0.9f, dot);
                canvas.drawLine(cx, cy - r * 0.10f, cx, cy + r * 0.45f, p);
                break;
            default:
                rect.set(cx - r, cy - r * 0.85f, cx + r, cy + r * 0.45f);
                canvas.drawRoundRect(rect, r * 0.35f, r * 0.35f, p);
                path.moveTo(cx - r * 0.35f, cy + r * 0.40f);
                path.lineTo(cx - r * 0.50f, cy + r * 0.90f);
                path.lineTo(cx + r * 0.10f, cy + r * 0.42f);
                canvas.drawPath(path, p);
                break;
        }
    }
}
