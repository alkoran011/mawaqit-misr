package com.alkoran.mawaqit;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.Calendar;

/** Home-screen widget: the next prayer, its time and how long is left. */
public class MawaqitWidget extends AppWidgetProvider {

    static void refreshAll(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        ComponentName me = new ComponentName(ctx, MawaqitWidget.class);
        int[] ids = manager.getAppWidgetIds(me);
        if (ids != null && ids.length > 0) {
            onUpdateStatic(ctx, manager, ids);
        }
        MawaqitClockWidget.refreshAll(ctx);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        onUpdateStatic(context, appWidgetManager, appWidgetIds);
    }

    /** النصوص الثلاثة للويدجت: اسم الصلاة القادمة، وقتها، والباقي عليها. */
    static String[] textsFor(Context ctx, long now) {
        double[] t = PrayerScheduler.timesFor(ctx, now);
        Calendar start = Calendar.getInstance();
        start.setTimeInMillis(now);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long startMs = start.getTimeInMillis();

        int next = -1;
        long nextMs = 0;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            long at = startMs + Math.round(t[i] * 60000.0);
            if (at > now) {
                next = i;
                nextMs = at;
                break;
            }
        }
        String label;
        String time;
        if (next < 0) {
            label = "الفجر غداً";
            time = PrayerCalc.hhmm(t[PrayerCalc.FAJR]);
            nextMs = startMs + 24L * 3600000L + Math.round(t[PrayerCalc.FAJR] * 60000.0);
        } else {
            label = PrayerScheduler.PRAYERS[next];
            time = PrayerCalc.hhmm(t[next]);
        }
        return new String[]{label, Ui.arabicNumber(time), left(nextMs - now)};
    }

    /** «باقي ٢ س ١٥ د» — أرقام عربية دايمًا. */
    static String left(long millis) {
        long minutes = Math.max(0, millis / 60000L);
        long h = minutes / 60;
        long m = minutes % 60;
        if (h <= 0) return "باقي " + Ui.arabicNumber(String.valueOf(m)) + " د";
        return "باقي " + Ui.arabicNumber(String.valueOf(h)) + " س "
                + Ui.arabicNumber(String.valueOf(m)) + " د";
    }

    private static void onUpdateStatic(Context ctx, AppWidgetManager manager, int[] ids) {
        long now = System.currentTimeMillis();
        String[] texts = textsFor(ctx, now);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        for (int id : ids) {
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget);
            views.setTextViewText(R.id.widget_next, "الصلاة القادمة: " + texts[0]);
            views.setTextViewText(R.id.widget_time, texts[1]);
            // العدّاد بيتحرك لوحده من غير ما الويدجت يتحدّث كل دقيقة
            views.setChronometer(R.id.widget_left,
                    PrayerScheduler.countdownBase(now, PrayerScheduler.nextPrayer(ctx)[1]),
                    "باقي %s", true);
            if (Build.VERSION.SDK_INT >= 24) {
                views.setChronometerCountDown(R.id.widget_left, true);
            }
            views.setTextViewText(R.id.widget_city, Ui.arabicNumber(PrayerScheduler.city(ctx)));
            views.setOnClickPendingIntent(R.id.widget_root, pi);
            manager.updateAppWidget(id, views);
        }
    }
}
