package com.alkoran.mawaqit;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;

/**
 * Schedules one alarm per prayer per day and turns those alarms into notifications.
 * All times are computed on the device; nothing here touches the network.
 */
public final class PrayerScheduler {

    public static final String PREFS = "mawaqit";
    public static final String KEY_MASTER = "notif_master";
    public static final String KEY_CITY = "city";
    public static final String CHANNEL = "prayer_times";
    public static final String EXTRA_PRAYER = "prayer";
    public static final String EXTRA_LABEL = "label";

    public static final String[] PRAYERS = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int DAYS_AHEAD = 3;

    private PrayerScheduler() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static double lat(Context ctx) {
        return Double.longBitsToDouble(prefs(ctx).getLong("lat", Double.doubleToLongBits(30.0444)));
    }

    public static double lon(Context ctx) {
        return Double.longBitsToDouble(prefs(ctx).getLong("lon", Double.doubleToLongBits(31.2357)));
    }

    public static String city(Context ctx) {
        return prefs(ctx).getString(KEY_CITY, "القاهرة");
    }

    public static boolean masterOn(Context ctx) {
        return prefs(ctx).getBoolean(KEY_MASTER, false);
    }

    public static boolean prayerOn(Context ctx, int index) {
        return prefs(ctx).getBoolean("notif_" + index, true);
    }

    /** Times in minutes after local midnight for the day that contains `when`. */
    public static double[] timesFor(Context ctx, long when) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(when);
        double tz = c.getTimeZone().getOffset(when) / 3600000.0;
        return PrayerCalc.times(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), lat(ctx), lon(ctx), tz);
    }

    public static void initChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "مواقيت الصلاة", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("تنبيه عند دخول وقت كل صلاة");
        ch.enableVibration(false);
        ch.setShowBadge(true);
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        ch.setSound(sound, attrs);
        nm.createNotificationChannel(ch);
    }

    /** Cancel and re-create the alarms for the next days, for the prayers that are switched on. */
    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        cancelAll(ctx);
        if (!masterOn(ctx)) return;

        Calendar day = Calendar.getInstance();
        for (int d = 0; d < DAYS_AHEAD; d++) {
            double[] t = timesFor(ctx, day.getTimeInMillis());
            Calendar start = Calendar.getInstance();
            start.setTimeInMillis(day.getTimeInMillis());
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);

            for (int i = 0; i < 6; i++) {
                if (i == PrayerCalc.SUNRISE) continue;      // sunrise is not a prayer
                if (!prayerOn(ctx, i)) continue;
                long at = start.getTimeInMillis() + Math.round(t[i] * 60000.0);
                if (at <= System.currentTimeMillis() + 5000) continue;

                Intent intent = new Intent(ctx, PrayerAlarmReceiver.class)
                        .putExtra(EXTRA_PRAYER, i)
                        .putExtra(EXTRA_LABEL, PRAYERS[i]);
                PendingIntent pi = PendingIntent.getBroadcast(ctx, d * 10 + i, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                boolean exact = true;
                if (Build.VERSION.SDK_INT >= 31) {
                    exact = am.canScheduleExactAlarms();
                }
                if (exact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                }
            }
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    public static void cancelAll(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int d = 0; d < DAYS_AHEAD; d++) {
            for (int i = 0; i < 6; i++) {
                Intent intent = new Intent(ctx, PrayerAlarmReceiver.class);
                PendingIntent pi = PendingIntent.getBroadcast(ctx, d * 10 + i, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                am.cancel(pi);
            }
        }
    }

    public static void showNow(Context ctx, int index) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannel(ctx);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 100 + index, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("حان الآن وقت صلاة " + PRAYERS[index])
                .setContentText(city(ctx) + " — " + PrayerCalc.hhmm(timesFor(ctx, System.currentTimeMillis())[index]))
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER);
        nm.notify(200 + index, b.build());
    }
}
