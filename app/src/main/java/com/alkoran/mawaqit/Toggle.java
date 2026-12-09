package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * مفتاح تشغيل مرسوم بإيدينا بدل Switch بتاع النظام: مسار ٥٢×٣٢dp ودايرة ٢٤dp جوّاه
 * دايمًا، بيقلب ناحية الشمال في الواجهة العربية، ومقاسه ثابت على كل الأجهزة.
 */
public class Toggle extends View {

    /** اللي بيحصل لما المستخدم يدوس على المفتاح. */
    public interface OnChange {
        void onChange(Toggle toggle, boolean checked);
    }

    private static final float TRACK_W_DP = 52f;
    private static final float TRACK_H_DP = 32f;
    private static final float THUMB_DP = 24f;
    private static final float INSET_DP = 4f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private final RectF thumb = new RectF();

    private boolean checked;
    private OnChange listener;

    public Toggle(Context c) {
        super(c);
        setFocusable(true);
        setClickable(true);
        setOnClickListener(v -> setChecked(!checked, true));
    }

    public boolean isChecked() {
        return checked;
    }

    /** بيغيّر الحالة من غير ما يبلّغ (لما الشاشة هي اللي بتصحّح المفتاح). */
    public void setChecked(boolean value) {
        setChecked(value, false);
    }

    public void setChecked(boolean value, boolean notify) {
        if (checked == value) return;
        checked = value;
        invalidate();
        if (notify && listener != null) listener.onChange(this, checked);
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    /** لون المسار الحالي، للاختبارات اللي بتتأكد إن كل الألوان من البالِت. */
    public int trackColor() {
        return checked ? Ui.SWITCH_TRACK_ON : Ui.SWITCH_TRACK_OFF;
    }

    /** لون الدايرة الحالي. */
    public int thumbColor() {
        return checked ? Ui.SWITCH_THUMB : Ui.TEXT;
    }

    /** حدود المسار بالبكسل، للاختبارات البصرية. */
    public RectF trackBounds() {
        return new RectF(track);
    }

    /** حدود الدايرة بالبكسل، للاختبارات البصرية. */
    public RectF thumbBounds() {
        return new RectF(thumb);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Ui.dp(getContext(), TRACK_W_DP), Ui.dp(getContext(), TRACK_H_DP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        track.set(0, 0, w, h);
        float r = h / 2f;
        float inset = Ui.dp(getContext(), INSET_DP);
        float d = Ui.dp(getContext(), THUMB_DP);
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        // مفعّل: الدايرة في آخر المسار ناحية اتجاه القراءة
        float cx = checked == !rtl ? w - inset - d / 2f : inset + d / 2f;
        thumb.set(cx - d / 2f, (h - d) / 2f, cx + d / 2f, (h + d) / 2f);

        trackPaint.setColor(checked ? Ui.SWITCH_TRACK_ON : Ui.SWITCH_TRACK_OFF);
        canvas.drawRoundRect(track, r, r, trackPaint);
        thumbPaint.setColor(checked ? Ui.SWITCH_THUMB : Ui.TEXT);
        canvas.drawOval(thumb, thumbPaint);
    }
}
