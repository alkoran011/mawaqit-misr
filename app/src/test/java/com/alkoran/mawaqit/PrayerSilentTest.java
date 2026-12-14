package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/** الصامت لكل صلاة، وسؤال إذن الإشعارات مرة واحدة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PrayerSilentTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void silentIsPerPrayer() {
        Context c = ctx();
        PrayerScheduler.setPrayerSilent(c, PrayerCalc.FAJR, true);
        assertTrue("الفجر لازم يبقى صامت", PrayerScheduler.prayerSilent(c, PrayerCalc.FAJR));
        assertFalse("العصر مالوش علاقة بالفجر", PrayerScheduler.prayerSilent(c, PrayerCalc.ASR));
        assertFalse("العشاء مالوش علاقة بالفجر", PrayerScheduler.prayerSilent(c, PrayerCalc.ISHA));
        PrayerScheduler.setPrayerSilent(c, PrayerCalc.FAJR, false);
        assertFalse("لازم يرجع بصوت", PrayerScheduler.prayerSilent(c, PrayerCalc.FAJR));
    }

    @Test
    public void silentPrayerPostsOnTheQuietChannelWithoutSound() {
        Context c = ctx();
        PrayerScheduler.setPrayerSilent(c, PrayerCalc.ASR, true);
        PrayerScheduler.showNow(c, PrayerCalc.ASR, false, 0);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);
        Notification n = snm.getNotification(200 + PrayerCalc.ASR);
        assertNotNull("مفيش إشعار اتنشر للعصر", n);
        assertEquals("الإشعار الصامت لازم يمشي على القناة الصامتة",
                PrayerScheduler.channelId(c, PrayerScheduler.CHANNEL_SILENT), n.getChannelId());
        assertNull("الإشعار الصامت مالوش صوت", n.sound);
    }

    @Test
    public void normalPrayerKeepsItsOwnChannel() {
        Context c = ctx();
        PrayerScheduler.setPrayerSilent(c, PrayerCalc.FAJR, false);
        PrayerScheduler.showNow(c, PrayerCalc.FAJR, false, 0);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = Shadows.shadowOf(nm).getNotification(200 + PrayerCalc.FAJR);
        assertNotNull("مفيش إشعار اتنشر للفجر", n);
        assertEquals("الفجر لازم يفضل على قناته العادية",
                PrayerScheduler.channelFor(c, PrayerCalc.FAJR), n.getChannelId());
    }

    @Test
    public void notificationPermissionIsAskedOnlyOnce() {
        Context c = ctx();
        FirstRun.markNotificationsAsked(c);
        assertTrue("بعد السؤال لازم يبقى متسجل إننا سألنا", FirstRun.notificationsAsked(c));
    }
}
