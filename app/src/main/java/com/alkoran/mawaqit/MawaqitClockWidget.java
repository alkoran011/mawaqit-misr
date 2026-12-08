package com.alkoran.mawaqit;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Small home-screen widget: the clock right now plus the next prayer. */
public class MawaqitClockWidget extends AppWidgetProvider {

    static void refreshAll(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        ComponentName me = new ComponentName(ctx, MawaqitClockWidget.class);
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
        String[] texts = MawaqitWidget.textsFor(ctx, System.currentTimeMillis());

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        java.util.Calendar now = java.util.Calendar.getInstance();
        String clock = Ui.arabicNumber(PrayerCalc.hhmm(
                now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)));

        for (int id : ids) {
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget_clock);
            // نص ابتدائي للساعة لحد ما TextClock يبدأ يعدّي لوحده
            views.setTextViewText(R.id.widget_clock_time, clock);
            views.setTextViewText(R.id.widget_clock_next, texts[0] + " " + texts[1]);
            views.setTextViewText(R.id.widget_clock_city, Ui.arabicNumber(PrayerScheduler.city(ctx)));
            views.setOnClickPendingIntent(R.id.widget_clock_root, pi);
            manager.updateAppWidget(id, views);
        }
    }
}
