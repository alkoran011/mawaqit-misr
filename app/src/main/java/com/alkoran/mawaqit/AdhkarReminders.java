package com.alkoran.mawaqit;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * تنبيهات الأذكار: الصباح والمساء والنوم. لكل واحد مفتاح ووقت بيتحفظوا، والتنبيه
 * بيتظبّط كل يوم من جديد على نفس الوقت، والضغط عليه بيفتح القسم نفسه.
 * كله على الجهاز، مفيش شبكة، ومفيش نص من عندنا: العنوان اسم القسم من ملف الأذكار.
 */
public final class AdhkarReminders {

    public static final String CHANNEL = "adhkar_reminders_v1";
    public static final String[] KINDS = {"morning", "evening", "sleep"};
    public static final String[] TITLES = {"أذكار الصباح", "أذكار المساء", "أذكار النوم"};
    private static final int[] DEFAULT_HOUR = {7, 18, 22};
    /** أكواد الأذونات ٥٠٠..٥٠٢، بعيدة عن أكواد الصلاة (٠..١٢٩) عشان مفيش تصادم. */
    private static final int CODE = 500;
    public static final String EXTRA_KIND = "adhkar_kind";

    private AdhkarReminders() {}

    private static String key(String kind, String what) {
        return "adhkar_" + kind + "_" + what;
    }

    public static int index(String kind) {
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].equals(kind)) return i;
        return 0;
    }

    public static boolean on(Context c, String kind) {
        return PrayerScheduler.prefs(c).getBoolean(key(kind, "on"), false);
    }

    public static void setOn(Context c, String kind, boolean value) {
        PrayerScheduler.prefs(c).edit().putBoolean(key(kind, "on"), value).apply();
    }

    public static int hour(Context c, String kind) {
        return PrayerScheduler.prefs(c).getInt(key(kind, "hour"), DEFAULT_HOUR[index(kind)]);
    }

    public static int minute(Context c, String kind) {
        return PrayerScheduler.prefs(c).getInt(key(kind, "minute"), 0);
    }

    public static void setTime(Context c, String kind, int hour, int minute) {
        PrayerScheduler.prefs(c).edit()
                .putInt(key(kind, "hour"), hour)
                .putInt(key(kind, "minute"), minute)
                .apply();
    }

    /** الوقت كما بيظهر في الشاشة والإشعار، بالساعة ١٢ وأرقام عربية. */
    public static String timeText(Context c, String kind) {
        return PrayerCalc.hhmm(hour(c, kind) * 60 + minute(c, kind));
    }

    /** أقرب ميعاد جاي للتنبيه: النهاردة لو لسه ما فاتش، وإلا بكرة. */
    public static long nextAt(Context c, int i) {
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, hour(c, KINDS[i]));
        at.set(Calendar.MINUTE, minute(c, KINDS[i]));
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if (at.getTimeInMillis() <= System.currentTimeMillis()) at.add(Calendar.DAY_OF_MONTH, 1);
        return at.getTimeInMillis();
    }

    /**
     * يمسح الأذونات القديمة ويظبّط المفتوح بس. بيتنادى بعد أي تغيير، وبعد البوت،
     * وبعد ما التنبيه يضرب (عشان يفضل شغال كل يوم من غير ما نفتح التطبيق).
     */
    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < KINDS.length; i++) {
            PendingIntent pi = pending(c, i);
            am.cancel(pi);
            if (!on(c, KINDS[i])) continue;
            // تنبيه ذكر مش موعد صلاة: مش محتاج دقة اللحظة، و setAndAllowWhileIdle
            // بيعدّي في وضع النوم من غير صلاحية المنبهات الدقيقة.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAt(c, i), pi);
        }
    }

    private static PendingIntent pending(Context c, int i) {
        Intent intent = new Intent(c, AdhkarReminderReceiver.class).putExtra(EXTRA_KIND, KINDS[i]);
        return PendingIntent.getBroadcast(c, CODE + i, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** قناة الإشعارات. النظام بيثبّت أهميتها أول مرة، فالمعرّف ثابت. */
    public static void initChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "تنبيهات الأذكار",
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("تنبيه بأذكار الصباح والمساء والنوم");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    /** إشعار تنبيه واحد، والضغط عليه بيفتح قسمه في التطبيق. */
    public static void show(Context c, String kind) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannel(c);
        int i = index(kind);

        Intent open = new Intent(c, MainActivity.class)
                .putExtra(EXTRA_KIND, kind)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(c, CODE + i, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(c, CHANNEL)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(TITLES[i])
                .setContentText("وقت " + TITLES[i] + " — اضغط لتقرأها")
                .setAutoCancel(true)
                .setContentIntent(content);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_DEFAULT);
        nm.notify(CODE + i, b.build());
    }
}
