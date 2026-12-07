package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONObject;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** شاشة الصلاة على النبي: أذكارها بمراجعها، وعدّاد مستقل عن المسبحة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SalawatTest {

    private static final int W = 1080, H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void everySalawatComesWithItsReference() {
        Activity a = activity();
        List<JSONObject> items = SalawatScreen.items(a);
        assertTrue("مفيش صيغ صلاة على النبي", items.size() >= 2);
        StringBuilder all = new StringBuilder();
        for (JSONObject it : items) {
            assertTrue("نص فاضي", it.optString("text").trim().length() > 10);
            assertTrue("مرجع فاضي", it.optString("reference").trim().length() > 3);
            all.append(it.optString("text")).append(' ');
        }
        assertTrue("صيغة الصلاة على النبي مش موجودة بالنص",
                bare(all.toString()).contains("اللهم صل على محمد"));

        List<JSONObject> virtues = SalawatScreen.virtues(a);
        assertTrue("مفيش فضل للصلاة على النبي", virtues.size() >= 5);
        for (JSONObject it : virtues) {
            assertTrue("نص فاضي في الفضل", it.optString("text").trim().length() > 10);
            assertTrue("مرجع فاضي في الفضل", it.optString("reference").trim().length() > 3);
        }
    }

    @Test
    public void theScreenShowsTheFormulasAndTheirVirtue() throws Exception {
        MainActivity a = (MainActivity) activity();
        a.showPageForTests(14);
        View page = a.visiblePageForTests();
        assertNotNull("شاشة الصلاة على النبي مش ظاهرة", page);
        assertTrue("الصيغة مش معروضة", findBare(page, "اللهم صل على محمد") != null);
        assertTrue("قسم الفضل مش معروض", findContaining(page, "فضل الصلاة على النبي") != null);
        assertTrue("مرجع الصيغة مش معروض", findContaining(page, "حصن المسلم") != null);
        View root = a.getWindow().getDecorView();
        shot(root, "salawat.png");
    }

    @Test
    public void itsCounterIsItsOwn() throws Exception {
        Activity a = activity();
        PrayerScheduler.prefs(a).edit()
                .putInt("salawat_count", 0)
                .putInt("tasbih_count_tasbih", 7).apply();
        View page = SalawatScreen.create(a);
        TextView button = findButton(page, "صلِّ على النبي");
        assertTrue("زرار الصلاة مش موجود", button != null);
        button.performClick();
        button.performClick();
        assertEquals(2, PrayerScheduler.prefs(a).getInt("salawat_count", 0));
        assertEquals("عدّاد المسبحة مايتأثرش", 7,
                PrayerScheduler.prefs(a).getInt("tasbih_count_tasbih", 0));
        shot(page, "salawat-counter.png");
    }

    @Test
    public void theHomeScreenHasItsCell() {
        MainActivity a = (MainActivity) activity();
        a.showPageForTests(14);
        assertEquals(14, a.currentPageForTests());
    }

    private void shot(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    /** النص من غير تشكيل، عشان المقارنة متتعلقش بشكل الحركات. */
    private static String bare(String t) {
        return t.replaceAll("[\\u0610-\\u061a\\u064b-\\u065f\\u0670\\u06d6-\\u06ed\\u0640]", "");
    }

    private static TextView findBare(View v, String part) {
        if (v instanceof TextView && bare(((TextView) v).getText().toString()).contains(part)) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findBare(g.getChildAt(i), part);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(part)) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findContaining(g.getChildAt(i), part);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findButton(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findButton(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
