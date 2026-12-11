package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * انحدار التنبيهات: الجدولة، إعادة التشغيل، تغيير المنطقة الزمنية، الوضع الصامت،
 * وإشعار الصلاة القادمة. دي بتشتغل على كود التطبيق نفسه مش على وصفه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AlarmTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private AlarmManager am(Context c) {
        return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    }

    private List<ShadowAlarmManager.ScheduledAlarm> alarms(Context c) {
        return Shadows.shadowOf(am(c)).getScheduledAlarms();
    }

    /** منبه الحارس اليومي مش صلاة: بيتشال من حسابات «أقرب صلاة». */
    private boolean isWatchdog(ShadowAlarmManager.ScheduledAlarm a) {
        try {
            android.content.Intent saved = Shadows.shadowOf(a.operation).getSavedIntent();
            return saved != null && saved.getComponent() != null
                    && WatchdogReceiver.class.getName().equals(saved.getComponent().getClassName());
        } catch (Exception e) {
            return false;
        }
    }

    /** أقرب مرة للصلاة دي: النهاردة لو لسه جاية، وإلا بكرة. */
    private long nextAt(Context c, int index) {
        long today = prayerToday(c, index);
        return today > System.currentTimeMillis() ? today : today + 86400000L;
    }

    private long prayerToday(Context c, int index) {
        double[] t = PrayerScheduler.timesFor(c, System.currentTimeMillis());
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        return start.getTimeInMillis() + Math.round(t[index] * 60000.0);
    }

    @Before
    public void turnNotificationsOn() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit()
                .putBoolean(PrayerScheduler.KEY_MASTER, true)
                .putBoolean(PrayerScheduler.KEY_NEXT_ON, true)
                .apply();
        for (int i = 0; i < 6; i++) {
            PrayerScheduler.setPrayerOn(c, i, true);
            PrayerScheduler.setPreMinutes(c, i, 0);
            PrayerScheduler.setOffset(c, i, 0);
        }
    }

    @Test
    public void everyPrayerGetsAnAlarmAndTheFirstOneIsTheNextPrayer() {
        Context c = ctx();
        PrayerScheduler.schedule(c);
        List<ShadowAlarmManager.ScheduledAlarm> list = alarms(c);
        assertTrue("مفيش تنبيهات مجدولة", list.size() >= 5);

        long earliest = Long.MAX_VALUE;
        for (ShadowAlarmManager.ScheduledAlarm a : list) {
            if (isWatchdog(a)) continue;
            if (a.triggerAtTime < earliest) earliest = a.triggerAtTime;
        }
        // أول تنبيه لازم يكون أقرب صلاة جاية، أو تنبيه «قبل الصلاة» لو مفعّل
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            long t = nextAt(c, i);
            if (t < best) best = t;
        }
        // فجر بكرة بيتحسب بتاريخ بكرة، فبيفرق دقيقة أو ديتين عن فجر النهاردة + يوم
        assertEquals("أول تنبيه مش على وقت الصلاة الجاية", best, earliest, 300000);
    }

    @Test
    public void theManualOffsetMovesTheAlarm() {
        Context c = ctx();
        PrayerScheduler.schedule(c);
        long before = prayerToday(c, PrayerCalc.ASR);

        PrayerScheduler.setOffset(c, PrayerCalc.ASR, 7);
        PrayerScheduler.schedule(c);

        long afterToday = prayerToday(c, PrayerCalc.ASR);
        assertEquals("تعديل الدقايق مش بيتحسب في المواقيت", 7 * 60000L, afterToday - before, 60000);

        long after = nextAt(c, PrayerCalc.ASR);
        boolean found = false;
        for (ShadowAlarmManager.ScheduledAlarm a : alarms(c)) {
            if (Math.abs(a.triggerAtTime - after) < 300000) found = true;
        }
        assertTrue("مفيش تنبيه على وقت العصر بعد التعديل", found);
    }

    /** عدد منبهات الصلوات بس (منبه الحارس اليومي مش صلاة). */
    private int prayerAlarms(Context c) {
        int n = 0;
        for (ShadowAlarmManager.ScheduledAlarm a : alarms(c)) if (!isWatchdog(a)) n++;
        return n;
    }

    @Test
    public void aRebootBringsTheAlarmsBack() {
        Context c = ctx();
        PrayerScheduler.schedule(c);
        int before = prayerAlarms(c);
        assertTrue(before > 0);

        // الموبايل قفل وفتح: كل منبهات الصلوات اتلغت من النظام
        PrayerScheduler.cancelAll(c);
        assertEquals("التنبيهات ما اتلغتش", 0, prayerAlarms(c));

        new BootReceiver().onReceive(c, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertEquals("التنبيهات ما رجعتش بعد إعادة التشغيل", before, prayerAlarms(c));
    }

    @Test
    public void aTimezoneChangeReArmsTheAlarmsAndKeepsEveryPrayer() {
        Context c = ctx();
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Africa/Cairo"));
            PrayerScheduler.schedule(c);
            int before = alarms(c).size();
            assertTrue("مفيش تنبيهات في الأول", before >= 5);

            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
            new BootReceiver().onReceive(c, new Intent(Intent.ACTION_TIMEZONE_CHANGED));

            assertTrue("التنبيهات اتلغت بعد تغيير المنطقة الزمنية",
                    alarms(c).size() >= before);
            for (int i = 0; i < 6; i++) {
                if (i == PrayerCalc.SUNRISE) continue;
                long at = nextAt(c, i);
                boolean found = false;
                for (ShadowAlarmManager.ScheduledAlarm a : alarms(c)) {
                    if (Math.abs(a.triggerAtTime - at) < 60000) found = true;
                }
                assertTrue("مفيش تنبيه لصلاة " + PrayerScheduler.PRAYERS[i]
                        + " بعد تغيير المنطقة الزمنية", found);
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    public void theAlarmChannelPlaysOnTheAlarmStreamSoSilentModeCannotKillIt() {
        Context c = ctx();
        PrayerScheduler.initChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = nm.getNotificationChannel(PrayerScheduler.CHANNEL);
        assertNotNull(ch);
        assertEquals("قناة الصلاة لازم تكون عالية الأهمية",
                NotificationManager.IMPORTANCE_HIGH, ch.getImportance());
        AudioAttributes attrs = ch.getAudioAttributes();
        assertNotNull("مفيش صوت على القناة", attrs);
        assertEquals("الصوت لازم يمشي على قناة المنبه مش الوسائط",
                AudioAttributes.USAGE_ALARM, attrs.getUsage());
    }

    @Test
    public void aPrayerNotificationIsAnAlarmThatCanComeOverTheLockScreen() {
        Context c = ctx();
        PrayerScheduler.showNow(c, PrayerCalc.MAGHRIB, false, 0);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);
        Notification n = snm.getNotification(200 + PrayerCalc.MAGHRIB);
        assertNotNull("مفيش إشعار للمغرب", n);
        assertEquals(Notification.CATEGORY_ALARM, n.category);
        assertNotNull("مفيش full-screen intent", n.fullScreenIntent);
    }

    @Test
    public void theNextPrayerNotificationStaysInTheBar() {
        Context c = ctx();
        PrayerScheduler.showNext(c);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);
        Notification n = snm.getNotification(PrayerScheduler.ID_NEXT);
        assertNotNull("مفيش إشعار للصلاة القادمة", n);
        assertTrue("الإشعار لازم يفضل ثابت", (n.flags & Notification.FLAG_ONGOING_EVENT) != 0);
        assertEquals(PrayerScheduler.CHANNEL_NEXT, n.getChannelId());
        assertTrue(String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE))
                .contains("الصلاة القادمة"));
    }
}
