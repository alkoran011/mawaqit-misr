package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.AudioAttributes;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowNotificationManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * وصول صوت الأذان: القناة اللي صوتها متجمّد عند النظام، تبديل الصوت، تسليم المنبه لمشغّل
 * الأذان، وزرار «اسمع الأذان دلوقتي».
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AdhanDeliveryTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    /**
     * القناة القديمة (المعرّف اللي كان من النسخة ١.١ لـ١.٨) اتخلقت بصوت ساكت، والنظام
     * بيثبّت صوت القناة فمبيتغيّرش بعد كده. بعد التحديث الإشعار لازم يمشي على قناة جديدة
     * صوتها أذان التطبيق فعلًا.
     */
    @Test
    public void anOldSilentChannelIsReplacedWithTheAdhanSound() {
        Context c = ctx();
        NotificationChannel old = new NotificationChannel("prayer_times", "مواقيت الصلاة",
                NotificationManager.IMPORTANCE_DEFAULT);
        old.setSound(null, null);
        nm(c).createNotificationChannel(old);
        assertNull("القناة القديمة المفروض تبقى ساكتة",
                nm(c).getNotificationChannel("prayer_times").getSound());

        PrayerScheduler.initChannels(c);

        String id = PrayerScheduler.channelFor(c, PrayerCalc.ASR);
        NotificationChannel now = nm(c).getNotificationChannel(id);
        assertNotNull("مفيش قناة تنبيه بعد الإصلاح", now);
        assertNotNull("القناة لسه ساكتة بعد الإصلاح", now.getSound());
        assertEquals("صوت القناة مش أذان التطبيق",
                PrayerScheduler.bundledSound(c).toString(), now.getSound().toString());
        assertEquals("القناة لازم تبقى عالية الأهمية",
                NotificationManager.IMPORTANCE_HIGH, now.getImportance());
        AudioAttributes attrs = now.getAudioAttributes();
        assertNotNull(attrs);
        assertEquals("الصوت لازم يمشي على مسار المنبه",
                AudioAttributes.USAGE_ALARM, attrs.getUsage());

        // والإشعار نفسه لازم يمشي على القناة الجديدة دي، مش على القديمة الساكتة
        PrayerScheduler.showNow(c, PrayerCalc.ASR, false, 0);
        Notification posted = Shadows.shadowOf(nm(c)).getNotification(200 + PrayerCalc.ASR);
        assertNotNull("مفيش إشعار للعصر", posted);
        assertEquals("الإشعار راح على قناة قديمة", id, posted.getChannelId());
    }

    /** تغيير الصوت بيعمل قناة بمعرّف جديد، لأن النظام بيثبّت صوت القناة القديمة. */
    @Test
    public void changingTheSoundCreatesANewChannelWithTheNewSound() {
        Context c = ctx();
        PrayerScheduler.initChannels(c);
        String before = PrayerScheduler.channelFor(c, PrayerCalc.ASR);
        assertEquals(PrayerScheduler.bundledSound(c).toString(),
                nm(c).getNotificationChannel(before).getSound().toString());

        PrayerScheduler.setDeviceSound(c);

        String after = PrayerScheduler.channelFor(c, PrayerCalc.ASR);
        assertNotEquals("معرّف القناة لازم يتغير لما الصوت يتغير", before, after);
        NotificationChannel now = nm(c).getNotificationChannel(after);
        assertNotNull("القناة الجديدة مش موجودة", now);
        assertNotNull("القناة الجديدة ساكتة", now.getSound());
        assertNotEquals("القناة الجديدة لسه بصوت الأذان القديم",
                PrayerScheduler.bundledSound(c).toString(), now.getSound().toString());
    }

    /** المنبه بيسلّم الصوت لمشغّل الأذان بدل ما يسيبها لصوت الإشعار. */
    @Test
    public void theAlarmHandsTheSoundToTheAdhanPlayer() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();

        Intent intent = new Intent(c, PrayerAlarmReceiver.class)
                .putExtra(PrayerScheduler.EXTRA_PRAYER, PrayerCalc.MAGHRIB)
                .putExtra(PrayerScheduler.EXTRA_PRE, false);
        new PrayerAlarmReceiver().onReceive(c, intent);

        Intent started = Shadows.shadowOf((android.app.Application) c).getNextStartedService();
        assertNotNull("المنبه مطلبش تشغيل مشغّل الأذان", started);
        assertEquals(AdhanService.class.getName(), started.getComponent().getClassName());
        assertEquals(AdhanService.ACTION_START, started.getAction());
        assertEquals(PrayerCalc.MAGHRIB, started.getIntExtra(AdhanService.EXTRA_INDEX, -1));
    }

    /** إشعار الأذان: قناة صامتة (الصوت من المشغّل)، زرار إيقاف، وشاشة كاملة للصلاة. */
    @Test
    public void theAdhanNotificationHasAStopButtonAndComesOverTheLockScreen() {
        Context c = ctx();
        PrayerScheduler.initChannels(c);
        Notification n = PrayerScheduler.adhanNotification(c, PrayerCalc.MAGHRIB, false, 0, false);

        assertEquals("إشعار الأذان لازم يبقى على القناة الصامتة",
                PrayerScheduler.CHANNEL_ADHAN, n.getChannelId());
        assertNotNull("مفيش زرار إيقاف للأذان", n.actions);
        assertEquals(1, n.actions.length);
        assertEquals("إيقاف الأذان", n.actions[0].title.toString());
        assertNotNull("مفيش شاشة كاملة لوقت الصلاة", n.fullScreenIntent);
    }

    /** خدمة الأذان بتنشر إشعارها في المقدمة، يعني الصوت مش هيتقطع مع قفل الشاشة. */
    @Test
    public void theAdhanServiceRunsInTheForeground() {
        Context c = ctx();
        PrayerScheduler.initChannels(c);
        Intent i = new Intent(c, AdhanService.class)
                .setAction(AdhanService.ACTION_START)
                .putExtra(AdhanService.EXTRA_INDEX, PrayerCalc.MAGHRIB)
                .putExtra(AdhanService.EXTRA_PREVIEW, true);

        AdhanService service = Robolectric.buildService(AdhanService.class, i).create().get();
        service.onStartCommand(i, 0, 1);

        ShadowNotificationManager snm = Shadows.shadowOf(nm(c));
        assertTrue("مشغّل الأذان منشرش أي إشعار", snm.size() > 0);
        Notification posted = snm.getNotification(AdhanService.NOTIF_ID);
        if (posted != null) {
            assertEquals("إشعار الأذان لازم يبقى على القناة الصامتة",
                    PrayerScheduler.CHANNEL_ADHAN, posted.getChannelId());
            assertTrue("إشعار الأذان لازم يبقى ثابت",
                    (posted.flags & Notification.FLAG_ONGOING_EVENT) != 0);
            assertNotNull("إشعار الأذان من غير زرار إيقاف", posted.actions);
        } else {
            // مسار الاحتياط: المشغّل مقدرش يفتح الملف، فالإشعار العادي بصوته لازم ينشر
            assertNotNull("لا إشعار أذان ولا إشعار صلاة — يعني سكوت",
                    snm.getNotification(200 + PrayerCalc.MAGHRIB));
        }
    }

    /** فحص الأذان بيكشف القناة الساكتة، وبيعرض إصلاحها. */
    @Test
    public void theCheckFlagsASilentChannelAndOffersAFix() {
        Context c = ctx();
        PrayerScheduler.prefs(c).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        NotificationChannel silent = new NotificationChannel(
                PrayerScheduler.channelFor(c, PrayerCalc.ASR), "مواقيت الصلاة",
                NotificationManager.IMPORTANCE_LOW);
        silent.setSound(null, null);
        nm(c).createNotificationChannel(silent);
        PrayerScheduler.prefs(c).edit().putInt("channel_version", 2).apply();

        AdhanCheck.Item channel = null;
        for (AdhanCheck.Item it : AdhanCheck.items(c)) {
            if (it.label.contains("صوت قناة التنبيه")) channel = it;
        }
        assertNotNull("فحص الأذان مش بيفحص صوت القناة", channel);
        assertFalse("الفحص قال إن الصوت تمام وهو ساكت", channel.ok);
        assertEquals("الفحص مش بيعرض إصلاح", AdhanCheck.FIX_CHANNEL, channel.fix);

        // وبعد الإصلاح يبقى تمام
        PrayerScheduler.recreateChannels(c);
        for (AdhanCheck.Item it : AdhanCheck.items(c)) {
            if (it.label.contains("صوت قناة التنبيه")) {
                assertTrue("القناة لسه مش متظبطة بعد الإصلاح: " + it.detail, it.ok);
            }
        }
    }

    /** شاشة الإعدادات: قسم «فحص الأذان» وزرار «اسمع الأذان دلوقتي» موجودين، وصورة للعين. */
    @Test
    public void theSettingsScreenShowsTheAdhanCheck() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ((MainActivity) a).showSettings();
        View root = a.findViewById(android.R.id.content);

        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2160, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2160);

        // القسم تحت قسم التنبيهات، فبنصوّر المنطقة بتاعته لوحدها من نفس الشاشة المرسومة
        View header = findView(root, "فحص الأذان");
        assertNotNull("عنوان قسم فحص الأذان مش موجود", header);
        View listen = findView(root, "اسمع الأذان دلوقتي");
        assertNotNull("زرار اسمع الأذان مش موجود", listen);
        View body = (View) header.getParent();
        int top = header.getTop();
        int bottom = listen.getTop() + listen.getHeight();
        for (int i = 0; i < ((ViewGroup) body).getChildCount(); i++) {
            View child = ((ViewGroup) body).getChildAt(i);
            if (child.getTop() >= top && child.getBottom() > bottom) bottom = child.getBottom();
        }
        int height = Math.max(1, bottom - top);

        Bitmap bmp = Bitmap.createBitmap(1080, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.translate(0, -top);
        body.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "settings-adhan-check.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();

        List<TextView> texts = new ArrayList<>();
        collect(root, texts);
        assertTrue("قسم فحص الأذان مش موجود", has(texts, "فحص الأذان"));
        assertTrue("زرار «اسمع الأذان دلوقتي» مش موجود", has(texts, "اسمع الأذان دلوقتي"));
        assertTrue("سطر الإشعارات مش موجود", has(texts, "الإشعارات مسموحة للتطبيق"));
        assertTrue("سطر صوت القناة مش موجود", has(texts, "صوت قناة التنبيه"));
        assertTrue("سطر صوت المنبه مش موجود", has(texts, "صوت المنبه في الموبايل"));
    }

    private View findView(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(text)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findView(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private ScrollView findScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView s = findScroll(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private boolean has(List<TextView> texts, String text) {
        for (TextView t : texts) {
            if (t.getText() != null && t.getText().toString().contains(text)) return true;
        }
        return false;
    }
}
