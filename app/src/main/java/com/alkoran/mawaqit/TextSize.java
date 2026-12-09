package com.alkoran.mawaqit;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * حجم خط النصوص الطويلة (الأحاديث والأدعية): ثلاث درجات، الاختيار بيتحفظ،
 * والشاشة المفتوحة بتتحدّث في نفس اللحظة من غير ما يقفل التطبيق.
 */
public final class TextSize {

    private static final String KEY = "text_scale";
    private static final String KEY_READING = "reading_mode";

    public static final float[] STEPS = {1f, 1.15f, 1.3f};
    public static final String[] LABELS = {"صغير", "متوسط", "كبير"};

    private TextSize() {}

    /** معامل الحجم المحفوظ. */
    public static float scale(android.content.Context c) {
        return PrayerScheduler.prefs(c).getFloat(KEY, 1f);
    }

    public static void set(android.content.Context c, float value) {
        PrayerScheduler.prefs(c).edit().putFloat(KEY, value).apply();
    }

    /** وضع القراءة: خلفية سادة بلا نقش ولا تدرّج، وتباعد أوسع بين السطور. */
    public static boolean reading(android.content.Context c) {
        return PrayerScheduler.prefs(c).getBoolean(KEY_READING, false);
    }

    public static void setReading(android.content.Context c, boolean on) {
        PrayerScheduler.prefs(c).edit().putBoolean(KEY_READING, on).apply();
    }

    /** زيادة تباعد السطور بالـdp: أوسع في وضع القراءة. */
    public static float lineExtra(android.content.Context c, float normalDp) {
        return reading(c) ? normalDp + 6f : normalDp;
    }

    /** مقاس النص بعد تطبيق الاختيار. */
    public static float sp(android.content.Context c, float base) {
        return base * scale(c);
    }

    /** شريط أزرار الحجم؛ after بيتنفّذ بعد كل تغيير عشان الشاشة تعيد رسم النصوص. */
    public static View chips(final Activity a, final Runnable after) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(row);
        row.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 6));

        TextView label = Ui.text(a, "حجم الخط", 11, Ui.MUTED, Ui.body(a));
        label.setPadding(0, 0, Ui.dp(a, 8), 0);
        row.addView(label);

        final TextView[] chips = new TextView[STEPS.length];
        final TextView read = Ui.text(a, "وضع القراءة", 11, Ui.TEXT, Ui.body(a));
        final Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            float now = scale(a);
            for (int i = 0; i < chips.length; i++) {
                boolean on = Math.abs(now - STEPS[i]) < 0.02f;
                chips[i].setTextColor(on ? Ui.BG : Ui.TEXT);
                chips[i].setBackground(Ui.rounded(a, on ? Ui.GOLD : Ui.CARD, 30,
                        on ? Ui.GOLD_DEEP : Ui.BORDER, 1));
            }
            boolean mode = reading(a);
            read.setTextColor(mode ? Ui.BG : Ui.TEXT);
            read.setBackground(Ui.rounded(a, mode ? Ui.GOLD : Ui.CARD, 30,
                    mode ? Ui.GOLD_DEEP : Ui.BORDER, 1));
        };
        for (int i = 0; i < STEPS.length; i++) {
            final float target = STEPS[i];
            TextView b = Ui.text(a, LABELS[i], 11, Ui.TEXT, Ui.body(a));
            b.setGravity(Gravity.CENTER);
            b.setPadding(Ui.dp(a, 10), Ui.dp(a, 5), Ui.dp(a, 10), Ui.dp(a, 5));
            b.setOnClickListener(v -> {
                set(a, target);
                paint[0].run();
                if (after != null) after.run();
            });
            chips[i] = b;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            row.addView(b, lp);
        }
        read.setGravity(Gravity.CENTER);
        read.setPadding(Ui.dp(a, 10), Ui.dp(a, 5), Ui.dp(a, 10), Ui.dp(a, 5));
        read.setOnClickListener(v -> {
            setReading(a, !reading(a));
            paint[0].run();
            repaintBackgrounds(a);
            if (after != null) after.run();
        });
        LinearLayout.LayoutParams readLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        readLp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
        row.addView(read, readLp);

        paint[0].run();
        return row;
    }

    /** يعيد دهان خلفيات الشاشة كلها بعد ما وضع القراءة يتغيّر. */
    static void repaintBackgrounds(Activity a) {
        android.view.ViewGroup root = a.findViewById(android.R.id.content);
        if (root != null) repaint(root);
    }

    private static void repaint(View v) {
        if (v.getBackground() instanceof ThemeBg) Ui.paintBackground(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) repaint(g.getChildAt(i));
        }
    }
}
