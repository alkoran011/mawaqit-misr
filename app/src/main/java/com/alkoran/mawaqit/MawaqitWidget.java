package com.alkoran.mawaqit;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.Calendar;

/** Home-screen widget: the next prayer and its time. */
public class MawaqitWidget extends AppWidgetProvider {

    static void refreshAll(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        ComponentName me = new ComponentName(ctx, MawaqitWidget.class);
        int[] ids = manager.getAppWidgetIds(me);
        if (ids != null && ids.length > 0) {
            onUpdateStatic(ctx, manager, ids);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        onUpdateStatic(context, appWidgetManager, appWidgetIds);
    }

    private static void onUpdateStatic(Context ctx, AppWidgetManager manager, int[] ids) {
        double[] t = PrayerScheduler.timesFor(ctx, System.currentTimeMillis());
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long startMs = start.getTimeInMillis();
        long now = System.currentTimeMillis();

        int next = -1;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            if (startMs + Math.round(t[i] * 60000.0) > now) { next = i; break; }
        }
        String name = next < 0 ? "الفجر" : PrayerScheduler.PRAYERS[next];
        String time = next < 0 ? PrayerCalc.hhmm(t[PrayerCalc.FAJR]) : PrayerCalc.hhmm(t[next]);
        String suffix = next < 0 ? "غداً" : "";

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        for (int id : ids) {
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget);
            views.setTextViewText(R.id.widget_next, "الصلاة القادمة: " + name + " " + suffix);
            views.setTextViewText(R.id.widget_time, time);
            views.setTextViewText(R.id.widget_city, PrayerScheduler.city(ctx));
            views.setOnClickPendingIntent(R.id.widget_root, pi);
            manager.updateAppWidget(id, views);
        }
    }
}
