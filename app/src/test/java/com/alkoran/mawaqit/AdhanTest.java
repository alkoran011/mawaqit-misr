package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.NotificationChannel;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.app.NotificationManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * صوت الأذان: أذان كامل جوه التطبيق نفسه (أوفلاين)، واختياره بيتحفظ وبيغيّر صوت قناة التنبيه فعلًا.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AdhanTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private TextView find(View v, String text) {
        List<TextView> all = new ArrayList<>();
        collect(v, all);
        for (TextView t : all) if (t.getText() != null && t.getText().toString().equals(text)) return t;
        return null;
    }

    @Test
    public void theBundledAdhanIsInsideTheApp() throws Exception {
        Activity a = activity();
        InputStream in = a.getResources().openRawResource(R.raw.adhan);
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) total += n;
        in.close();
        assertTrue("ملف الأذان ناقص أو صغير: " + total, total > 500000);
    }

    @Test
    public void theAppAdhanIsTheDefaultAndCanBeChanged() {
        Context c = RuntimeEnvironment.getApplication();
        assertTrue("الافتراضي لازم يكون أذان التطبيق", PrayerScheduler.usingBundledSound(c));
        assertEquals(PrayerScheduler.BUNDLED_SOUND_NAME, PrayerScheduler.soundName(c));

        PrayerScheduler.initChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        assertNotNull(nm);
        NotificationChannel ch = nm.getNotificationChannel(PrayerScheduler.CHANNEL);
        assertNotNull("قناة تنبيه الصلاة مش موجودة", ch);
        assertNotNull("قناة التنبيه من غير صوت", ch.getSound());
        assertEquals("صوت القناة مش أذان التطبيق",
                PrayerScheduler.bundledSound(c).toString(), ch.getSound().toString());

        PrayerScheduler.setDeviceSound(c);
        assertTrue("اختيار نغمة الجهاز مش محفوظ", !PrayerScheduler.usingBundledSound(c));
        assertEquals("نغمة الجهاز", PrayerScheduler.soundName(c));
    }

    @Test
    public void theSettingsScreenOffersTheAppAdhan() throws Exception {
        Activity a = activity();
        ((MainActivity) a).showSettings();
        View root = a.findViewById(android.R.id.content);
        // سكرين شوت لقسم الصوت عشان يبان بعينه
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2160, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2160);
        Bitmap bmp = Bitmap.createBitmap(1080, 2160, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "settings-sound.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertNotNull("زر أذان التطبيق مش في الإعدادات",
                find(root, "أذان التطبيق (شغال أوفلاين)"));
        assertNotNull("زر النغمة من الجهاز مش موجود", find(root, "نغمة من الجهاز"));
        assertNotNull("زر بدون صوت مش موجود", find(root, "بدون صوت"));
    }
}
