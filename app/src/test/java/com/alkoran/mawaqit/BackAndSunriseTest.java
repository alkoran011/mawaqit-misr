package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.Calendar;
import java.util.List;

/**
 * زرار الرجوع في كل شاشة، وتنبيه الشروق.
 *
 * الرجوع: من أندرويد ١٥ (targetSdk 35 وفوق) النظام بيسيب onBackPressed وبيستخدم
 * OnBackInvokedCallback، فالتطبيق بيسجّل callback وبيوجّه الاتنين على نفس المسار.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BackAndSunriseTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    /** نفس اللي بيتنادى من زرار الرجوع ومن الرجوع التنبؤي. */
    private void pressBack(MainActivity a) {
        a.handleBackPressed();
    }

    @Test
    public void theBackHandlerIsRegisteredWithTheSystem() {
        MainActivity a = activity();
        assertTrue("مفيش callback مسجّل عند النظام — زرار الرجوع هيتجاهل التطبيق",
                a.backCallbackInstalledForTests());
    }

    @Test
    public void backFromEverySectionGoesHome() {
        MainActivity a = activity();
        a.showPageForTests(0);
        View home = a.visiblePageForTests();
        assertNotNull(home);

        for (int section = 1; section <= 17; section++) {
            a.showPageForTests(section);
            View opened = a.visiblePageForTests();
            assertNotNull("القسم " + section + " مفتحش", opened);

            pressBack(a);
            assertSame("الرجوع من القسم " + section + " مرجّعش للرئيسية",
                    home, a.visiblePageForTests());
        }
    }

    @Test
    public void backClosesTheAppOnlyFromTheHomeScreen() {
        MainActivity a = activity();
        a.showPageForTests(0);
        assertFalse("التطبيق كان مقفول من الأول", a.isFinishing());
        pressBack(a);
        assertTrue("الرجوع من الرئيسية مقلبش التطبيق", a.isFinishing());
    }

    // ------------------------------------------------------------------ الشروق

    @Test
    public void sunriseIsOffByDefaultAndCanBeSwitchedOn() {
        Context c = ctx();
        assertFalse("الشروق لازم يبقى مقفول افتراضيًا", PrayerScheduler.prayerOn(c, PrayerCalc.SUNRISE));
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            assertTrue("تنبيه " + PrayerScheduler.PRAYERS[i] + " لازم يبقى مفعّل افتراضيًا",
                    PrayerScheduler.prayerOn(c, i));
        }
        PrayerScheduler.setPrayerOn(c, PrayerCalc.SUNRISE, true);
        assertTrue(PrayerScheduler.prayerOn(c, PrayerCalc.SUNRISE));
    }

    @Test
    public void sunriseGetsItsOwnAlarmWhenSwitchedOn() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        PrayerScheduler.setPrayerOn(c, PrayerCalc.SUNRISE, true);

        PrayerScheduler.schedule(c);

        long sunrise = prayerToday(c, PrayerCalc.SUNRISE);
        long next = sunrise > System.currentTimeMillis() ? sunrise : sunrise + 86400000L;
        boolean found = false;
        ShadowAlarmManager sam = Shadows.shadowOf(
                (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE));
        List<ShadowAlarmManager.ScheduledAlarm> alarms = sam.getScheduledAlarms();
        for (ShadowAlarmManager.ScheduledAlarm a : alarms) {
            if (Math.abs(a.triggerAtTime - next) < 60000) found = true;
        }
        assertTrue("مفيش تنبيه على وقت الشروق بعد ما اتفعّل", found);
    }

    @Test
    public void sunriseAlertsWithAToneAndNoAdhan() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        PrayerScheduler.setPrayerOn(c, PrayerCalc.SUNRISE, true);
        PrayerScheduler.initChannels(c);

        Intent intent = new Intent(c, PrayerAlarmReceiver.class)
                .putExtra(PrayerScheduler.EXTRA_PRAYER, PrayerCalc.SUNRISE)
                .putExtra(PrayerScheduler.EXTRA_PRE, false);
        new PrayerAlarmReceiver().onReceive(c, intent);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = Shadows.shadowOf(nm).getNotification(PrayerScheduler.ID_SUNRISE);
        assertNotNull("مفيش تنبيه شروق", n);
        assertEquals("تنبيه الشروق لازم يمشي على قناته",
                PrayerScheduler.channelFor(c, PrayerCalc.SUNRISE), n.getChannelId());

        NotificationChannel ch = nm.getNotificationChannel(
                PrayerScheduler.channelFor(c, PrayerCalc.SUNRISE));
        assertNotNull("قناة الشروق مش موجودة", ch);
        assertNotNull("قناة الشروق ساكتة", ch.getSound());

        // الشروق مش صلاة: مفيش أذان بيتشغّل
        assertNull("الشروق شغّل الأذان — المفروض تنبيه عادي بس",
                Shadows.shadowOf((android.app.Application) c).getNextStartedService());
    }

    @Test
    public void theSunriseSwitchIsInTheSettingsScreen() throws Exception {
        MainActivity a = activity();
        a.showSettings();
        View root = a.findViewById(android.R.id.content);
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2160, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2160);

        View sunrise = findText(root, "الشروق");
        assertNotNull("سويتش الشروق مش في الإعدادات", sunrise);

        // صورة لقسم التنبيهات كله: الشروق لازم يبان فيه زي باقي الأوقات
        View from = findText(root, "تنبيه عند وقت كل صلاة");
        assertNotNull(from);
        View body = (View) from.getParent();
        int top = from.getTop() - 60;
        int bottom = sunrise.getTop() + sunrise.getHeight() + 30;
        int height = Math.max(1, bottom - top);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(1080, height,
                android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
        canvas.translate(0, -top);
        body.draw(canvas);
        java.io.File dir = new java.io.File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        java.io.FileOutputStream out = new java.io.FileOutputStream(
                new java.io.File(dir, "settings-sunrise-switch.png"));
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        out.close();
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

    private View findText(View v, String text) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().contains(text)) return v;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
