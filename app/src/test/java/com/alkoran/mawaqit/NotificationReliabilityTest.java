package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlarmManager;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * موثوقية التنبيه: المنبهات لازم ترجع لوحدها بعد إعادة تشغيل الموبايل أو تغيير التوقيت،
 * وأول منبه لازم يكون الصلاة القادمة بالظبط، وقناة التنبيه لازم تكون موجودة بصوت.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NotificationReliabilityTest {

    private Application app;

    @Before
    public void setUp() {
        app = org.robolectric.RuntimeEnvironment.getApplication();
        PrayerScheduler.prefs(app).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
    }

    private AlarmManager alarms() {
        return (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
    }

    private List<?> scheduled() {
        return shadowOf(alarms()).getScheduledAlarms();
    }

    private static long triggerOf(Object scheduledAlarm) throws Exception {
        try {
            return scheduledAlarm.getClass().getField("triggerAtTime").getLong(scheduledAlarm);
        } catch (NoSuchFieldException e) {
            return ((Long) scheduledAlarm.getClass().getMethod("getTriggerAtTime")
                    .invoke(scheduledAlarm)).longValue();
        }
    }

    /** منبه الحارس اليومي مش صلاة: بيتشال من حسابات «أقرب صلاة». */
    private static boolean isWatchdog(Object a) {
        try {
            Object op = a.getClass().getField("operation").get(a);
            android.content.Intent saved = shadowOf((android.app.PendingIntent) op).getSavedIntent();
            return saved != null && saved.getComponent() != null
                    && WatchdogReceiver.class.getName().equals(saved.getComponent().getClassName());
        } catch (Exception e) {
            return false;
        }
    }

    private long earliest() throws Exception {
        long best = Long.MAX_VALUE;
        for (Object a : scheduled()) {
            if (isWatchdog(a)) continue;
            long t = triggerOf(a);
            if (t < best) best = t;
        }
        return best;
    }

    @Test
    public void theAlarmsComeBackAfterAReboot() throws Exception {
        PrayerScheduler.cancelAll(app);
        assertEquals("المنبهات ما اتلغتش قبل الاختبار", 0, scheduled().size());
        new BootReceiver().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertTrue("مفيش منبهات بعد إعادة التشغيل", scheduled().size() >= 5);
        assertTrue("أول منبه في الماضي", earliest() > System.currentTimeMillis());
    }

    @Test
    public void aTimezoneChangeRearmsTheAlarms() throws Exception {
        PrayerScheduler.cancelAll(app);
        new BootReceiver().onReceive(app, new Intent(Intent.ACTION_TIMEZONE_CHANGED));
        assertTrue("تغيير التوقيت ضيّع المنبهات", scheduled().size() >= 5);
        assertTrue("أول منبه بعد تغيير التوقيت في الماضي", earliest() > System.currentTimeMillis());
    }

    @Test
    public void theFirstAlarmIsTheNextPrayer() throws Exception {
        PrayerScheduler.schedule(app);
        long now = System.currentTimeMillis();
        double[] times = PrayerScheduler.timesFor(app, now);
        Calendar start = Calendar.getInstance();
        start.setTimeInMillis(now);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long expected = Long.MAX_VALUE;
        // النهارده وبكرة: بعد آخر صلاة في اليوم الصلاة الجاية بتبقى فجر بكرة.
        for (int day = 0; day < 2; day++) {
            long dayStart = start.getTimeInMillis() + day * 86400000L;
            double[] dayTimes = day == 0 ? times : PrayerScheduler.timesFor(app, dayStart);
            for (int i = 0; i < 6; i++) {
                if (i == PrayerCalc.SUNRISE) continue;
                long at = dayStart + Math.round(dayTimes[i] * 60000.0);
                if (at > now + 5000 && at < expected) expected = at;
            }
        }
        long first = earliest();
        assertTrue("أول منبه مش هو الصلاة القادمة: فرق "
                + ((first - expected) / 60000) + " دقيقة", Math.abs(first - expected) <= 60000);
    }

    @Test
    public void changingTheCityMovesTheAlarms() throws Exception {
        PrayerScheduler.schedule(app);
        long cairo = earliest();
        PrayerScheduler.prefs(app).edit()
                .putLong("lat", Double.doubleToLongBits(31.2001))
                .putLong("lon", Double.doubleToLongBits(29.9187))
                .putString(PrayerScheduler.KEY_CITY, "الإسكندرية")
                .apply();
        PrayerScheduler.schedule(app);
        long alex = earliest();
        assertTrue("المنبهات ما اتحركتش مع تغيير المدينة", Math.abs(alex - cairo) > 60000);
        assertTrue("منبه الإسكندرية في الماضي", alex > System.currentTimeMillis());
    }

    @Test
    public void thePrayerChannelHasSoundAndFajrAlsoVibrates() {
        PrayerScheduler.initChannel(app);
        PrayerScheduler.schedule(app);
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = nm.getNotificationChannel(
                PrayerScheduler.channelFor(app, PrayerCalc.ASR));
        assertNotNull("قناة تنبيه الصلاة مش موجودة", ch);
        assertNotNull("قناة تنبيه الصلاة من غير صوت", ch.getSound());
        assertTrue("قناة تنبيه الصلاة مش مهمة", ch.getImportance() >= NotificationManager.IMPORTANCE_HIGH);
        NotificationChannel fajr = nm.getNotificationChannel(
                PrayerScheduler.channelFor(app, PrayerCalc.FAJR));
        assertNotNull("قناة الفجر مش موجودة", fajr);
        assertTrue("قناة الفجر من غير اهتزاز", fajr.shouldVibrate());
        assertNotNull("قناة الفجر من غير صوت", fajr.getSound());
    }
}
