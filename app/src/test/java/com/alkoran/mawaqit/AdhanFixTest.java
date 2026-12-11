package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * إصلاح الأذان: الصوت مش بيطلع والتنبيه بييجي.
 *
 * الرابط المحفوظ لصوت الأذان كان معرّف مورد، ومعرّفات الموارد بتتغيّر مع كل بناء، فبعد
 * التحديث الرابط القديم بيشاور على حاجة مش صوت (أو مش موجودة) ← التنبيه يظهر ساكت.
 * معاه: خرق الصامت رجع لقنوات الصلاة، بند «ملف الأذان مقروء» و«آخر محاولة أذان»،
 * والحارس اليومي اللي بيعيد الجدولة من غير ما التطبيق يتفتح.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AdhanFixTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    @Test
    public void legacyResourceUriFallsBackToTheBundledAdhan() {
        Context c = ctx();
        // زي رابط محفوظ من نسخة قديمة: معرّف مورد مش موجود في البناء الحالي
        PrayerScheduler.prefs(c).edit().putString(PrayerScheduler.KEY_SOUND,
                "android.resource://" + c.getPackageName() + "/999999").apply();
        assertEquals("الرابط القديم فضل زي ما هو فالصوت هيسكت",
                PrayerScheduler.bundledSound(c).toString(),
                PrayerScheduler.soundUriFor(c).toString());
    }

    @Test
    public void deviceToneChoiceStillWorks() {
        Context c = ctx();
        PrayerScheduler.setDeviceSound(c);
        assertNotNull("نغمة الجهاز ضاعت بعد التصحيح", PrayerScheduler.soundUriFor(c));
    }

    @Test
    public void noSoundChoiceStaysSilent() {
        Context c = ctx();
        PrayerScheduler.setSound(c, null, "بدون صوت");
        assertEquals("«بدون صوت» ما اتحترمش", null, PrayerScheduler.soundUriFor(c));
    }

    @Test
    public void checkScreenShowsSilentSoundFileAndLastAttempt() {
        Context c = ctx();
        boolean dnd = false, file = false, last = false;
        for (AdhanCheck.Item it : AdhanCheck.items(c)) {
            if (it.label.contains("صامت")) dnd = true;
            if (it.label.contains("ملف الأذان")) file = true;
            if (it.label.contains("آخر محاولة")) last = true;
        }
        assertTrue("بند الوضع الصامت ناقص", dnd);
        assertTrue("بند ملف الأذان ناقص", file);
        assertTrue("بند آخر محاولة أذان ناقص", last);
    }

    @Test
    public void lastAttemptIsRecordedAndShown() {
        Context c = ctx();
        PrayerScheduler.noteAdhan(c, "service-refused");
        boolean found = false;
        for (AdhanCheck.Item it : AdhanCheck.items(c)) {
            if (it.label.contains("آخر محاولة")) {
                found = true;
                assertFalse("رفض الخدمة لازم يبان كمشكلة", it.ok);
                assertTrue("السبب مش مكتوب: " + it.detail, it.detail.contains("رفض"));
            }
        }
        assertTrue(found);
    }

    @Test
    public void prayerChannelsBreakThroughSilentWhenAllowed() throws Exception {
        Context c = ctx();
        NotificationManager manager = nm(c);
        Object shadow = Shadows.shadowOf(manager);
        boolean granted = false;
        try {
            shadow.getClass().getMethod("setNotificationPolicyAccessGranted", boolean.class)
                    .invoke(shadow, true);
            granted = true;
        } catch (Exception ignored) {
        }
        Assume.assumeTrue("Robolectric مابيدعمش منح إذن الصامت", granted);
        PrayerScheduler.initChannels(c);
        for (int index : new int[]{PrayerCalc.FAJR, PrayerCalc.ASR, PrayerCalc.SUNRISE}) {
            String id = PrayerScheduler.channelFor(c, index);
            NotificationChannel ch = manager.getNotificationChannel(id);
            assertNotNull("قناة مش موجودة: " + id, ch);
            assertTrue("القناة مش بتخرق الصامت: " + id, ch.canBypassDnd());
        }
    }

    @Test
    public void channelsStillBuildWithoutPolicyAccess() {
        Context c = ctx();
        PrayerScheduler.initChannels(c);
        NotificationChannel ch = nm(c).getNotificationChannel(
                PrayerScheduler.channelFor(c, PrayerCalc.ASR));
        assertNotNull("القناة مابنتش من غير إذن الصامت", ch);
        assertFalse("خرق الصامت اتفعّل من غير إذن", ch.canBypassDnd());
    }

    @Test
    public void watchdogIsArmedEvenWhenPrayerAlertsAreOff() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, false).apply();
        PrayerScheduler.schedule(c);
        assertTrue("الحارس اليومي مش متسلّح والتنبيهات مقفولة", watchdogScheduled(c));
    }

    /** هل منبه الحارس اليومي متسلّح فعلًا في AlarmManager؟ */
    private boolean watchdogScheduled(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (Object a : Shadows.shadowOf(am).getScheduledAlarms()) {
            try {
                Object op = a.getClass().getField("operation").get(a);
                Intent saved = Shadows.shadowOf((android.app.PendingIntent) op).getSavedIntent();
                if (saved != null && saved.getComponent() != null
                        && WatchdogReceiver.class.getName()
                        .equals(saved.getComponent().getClassName())) return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    @Test
    public void watchdogBringsTheAlarmsBack() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PrayerScheduler.cancelAll(c);
        assertEquals("المنبهات ما اتلغتش قبل الاختبار", 0,
                Shadows.shadowOf(am).getScheduledAlarms().size());
        new WatchdogReceiver().onReceive(c, new Intent());
        assertTrue("الحارس مارجّعش منبهات الصلوات",
                Shadows.shadowOf(am).getScheduledAlarms().size() >= 5);
    }
}
