package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;

/**
 * تقويم الصلاة: مواقيت الشهر كله محسوبة على الجهاز بنفس معادلات شاشة المواقيت،
 * ومعاها التاريخ الهجري لكل يوم. مفيش أي وقت مخزّن أو ثابت.
 */
public final class PrayerCalendarScreen {

    private static final String[] FIVE = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] FIVE_INDEX = {0, 2, 3, 4, 5};

    private PrayerCalendarScreen() {}

    public static View create(final Activity a) {
        final SharedPreferences p = PrayerScheduler.prefs(a);
        final double lat = Double.longBitsToDouble(p.getLong("lat", Double.doubleToLongBits(30.0444)));
        final double lon = Double.longBitsToDouble(p.getLong("lon", Double.doubleToLongBits(31.2357)));

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        Ui.rtl(head);

        final TextView title = Ui.text(a, "", 20, Ui.GOLD, Ui.display(a));
        head.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Calendar shown = Calendar.getInstance();
        final ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        final LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 72));

        TextView prev = Ui.text(a, "السابق", 12, Ui.GOLD, Ui.body(a));
        prev.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        prev.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        prev.setOnClickListener(v -> {
            shown.add(Calendar.MONTH, -1);
            fill(a, body, title, shown, lat, lon);
        });
        TextView next = Ui.text(a, "التالي", 12, Ui.GOLD, Ui.body(a));
        next.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        next.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        next.setOnClickListener(v -> {
            shown.add(Calendar.MONTH, 1);
            fill(a, body, title, shown, lat, lon);
        });
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.setMarginStart(Ui.dp(a, 8));
        head.addView(prev, nlp);
        LinearLayout.LayoutParams nlp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp2.setMarginStart(Ui.dp(a, 8));
        head.addView(next, nlp2);

        page.addView(head);
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        fill(a, body, title, shown, lat, lon);
        return page;
    }

    private static void fill(Activity a, LinearLayout body, TextView title, Calendar shown,
                             double lat, double lon) {
        body.removeAllViews();
        int year = shown.get(Calendar.YEAR);
        int month = shown.get(Calendar.MONTH) + 1;

        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MMMM y", new Locale("ar", "EG"));
        title.setText(Ui.arabicDigits(f.format(shown.getTime())));

        int method = PrayerScheduler.method(a);
        int[] off = PrayerScheduler.offsets(a);
        double tz = shown.getTimeZone().getOffset(shown.getTimeInMillis()) / 3600000.0;

        int days = shown.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int day = 1; day <= days; day++) {
            Calendar c = Calendar.getInstance();
            c.set(year, month - 1, day, 12, 0, 0);
            double[] t = PrayerCalc.times(year, month, day, lat, lon, tz, method);

            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
            row.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
            Ui.rtl(row);

            LinearLayout dayCol = new LinearLayout(a);
            dayCol.setOrientation(LinearLayout.VERTICAL);
            dayCol.setGravity(Gravity.CENTER);
            TextView dnum = Ui.text(a, Mushaf.arabic(day), 15, Ui.TEXT, Ui.numbers(a));
            dnum.setGravity(Gravity.CENTER);
            dayCol.addView(dnum);
            java.time.chrono.HijrahDate h = java.time.chrono.HijrahDate.from(
                    java.time.LocalDate.of(year, month, day));
            TextView hnum = Ui.text(a, "هـ " + Mushaf.arabic(
                    h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)), 9, Ui.MUTED, Ui.body(a));
            hnum.setGravity(Gravity.CENTER);
            dayCol.addView(hnum);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    Ui.dp(a, 44), ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.setMarginEnd(Ui.dp(a, 8));
            row.addView(dayCol, dlp);

            for (int k = 0; k < FIVE.length; k++) {
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                TextView nm = Ui.text(a, FIVE[k], 9, Ui.MUTED, Ui.body(a));
                nm.setGravity(Gravity.CENTER);
                col.addView(nm);
                TextView tm = Ui.text(a, Ui.arabicDigits(
                        PrayerCalc.hhmm(t[FIVE_INDEX[k]] + off[FIVE_INDEX[k]])), 11, Ui.TEXT, Ui.numbers(a));
                tm.setGravity(Gravity.CENTER);
                col.addView(tm);
                row.addView(col, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(a, 6);
            body.addView(row, rlp);
        }

        TextView note = Ui.text(a, "الحساب: " + PrayerScheduler.methodName(a) + " — بيتم على الجهاز",
                10, Ui.MUTED, Ui.body(a));
        note.setPadding(0, Ui.dp(a, 10), 0, 0);
        body.addView(note);
    }
}
