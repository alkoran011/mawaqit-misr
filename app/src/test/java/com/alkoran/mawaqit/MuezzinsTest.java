package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.InputStream;

/** خمسة مؤذنين بترخيص واضح، كل واحد بيتسمّع قبل الاختيار، والاختيار بيغيّر صوت المنبه. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class MuezzinsTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void fiveVoicesEachWithItsLicenceAndSource() {
        assertEquals("عدد المؤذنين", 5, Muezzins.LIST.length);
        for (Muezzins.M m : Muezzins.LIST) {
            assertTrue("اسم فاضي", m.name.trim().length() > 0);
            assertTrue("ترخيص مش واضح: " + m.name,
                    m.licence.startsWith("CC0") || m.licence.startsWith("CC BY"));
            assertTrue("مصدر مش مكتوب: " + m.name,
                    m.source.startsWith("https://commons.wikimedia.org/"));
            assertTrue("ملف الصوت مش موجود: " + m.name, m.raw != 0);
        }
    }

    @Test
    public void everyAudioFileIsARealOggAndNotEmpty() throws Exception {
        Context c = ctx();
        int[] raws = {R.raw.adhan, R.raw.adhan_m1, R.raw.adhan_m2, R.raw.adhan_m3,
                R.raw.adhan_m4, R.raw.adhan_m5};
        for (int raw : raws) {
            InputStream in = c.getResources().openRawResource(raw);
            byte[] head = new byte[4];
            assertTrue("الملف فاضي", in.read(head) == 4);
            int total = 4;
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) total += n;
            in.close();
            assertEquals("الملف مش Ogg", "OggS", new String(head, "US-ASCII"));
            assertTrue("ملف الصوت صغير أوي", total > 150000);
        }
    }

    @Test
    public void choosingAMuezzinChangesTheAlarmSound() {
        Context c = ctx();
        Muezzins.setIndex(c, Muezzins.APP_ADHAN);
        assertEquals("الافتراضي لازم يكون أذان التطبيق", Muezzins.APP_ADHAN, Muezzins.index(c));
        assertEquals("android.resource://" + c.getPackageName() + "/" + R.raw.adhan,
                PrayerScheduler.bundledSound(c).toString());

        Muezzins.setIndex(c, 1);
        Uri second = PrayerScheduler.bundledSound(c);
        assertEquals("android.resource://" + c.getPackageName() + "/" + R.raw.adhan_m2,
                second.toString());
        assertEquals("أذان ٢", Muezzins.name(c));

        Muezzins.setIndex(c, Muezzins.APP_ADHAN);
    }

    @Test
    public void theScreenHasAListenButtonForEveryVoice() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View list = MuezzinScreen.build(a);
        assertEquals("كل صوت لازم يكون جنبه «استمع»", 6, countText(list, "استمع"));
        assertTrue("مفيش زرار اختيار", countText(list, "اختيار") >= 1);
    }

    private static int countText(View v, String text) {
        int n = 0;
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) n++;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += countText(g.getChildAt(i), text);
        }
        return n;
    }
}
