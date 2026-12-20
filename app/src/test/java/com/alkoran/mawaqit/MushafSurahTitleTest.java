package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * فاصل السورة: اسم السورة + مكية/مدنية + عدد الآيات، والصورة عند انتقال سورة في نص الصفحة.
 * صفحة ٢٢١ فيها آخر يونس وأول هود، وهي نفس الصفحة اللي في صورة محمد.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafSurahTitleTest {

    private static final int W = 1080;
    private static final int H = 2160;
    private static final int PAGE = 221;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private MushafView view(Activity a, boolean meta, boolean continuous) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, PAGE));
        FrameLayout parent = new FrameLayout(a);
        parent.addView(v, new FrameLayout.LayoutParams(W, H));
        parent.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, W, H);
        v.setContinuousForTests(continuous);
        v.setSurahMetaForTests(meta);
        return v;
    }

    private Bitmap shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
        return bmp;
    }

    /** نص بيانات السورة زي ما المفروض يظهر، مبني من quran.json نفسه. */
    private String expectedMeta(Activity a, String name) {
        JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        int number = TafsirScreen.surahByName(a, name);
        assertTrue("السورة مش موجودة في الفهرس: " + name, number > 0);
        for (int i = 0; i < surahs.length(); i++) {
            JSONObject s = surahs.optJSONObject(i);
            if (s == null || s.optInt("number", -1) != number) continue;
            String rev = "Meccan".equalsIgnoreCase(s.optString("revelation")) ? "مكية" : "مدنية";
            return rev + " · " + Mushaf.arabic(s.optInt("ayah_count", 0)) + " آية";
        }
        return "";
    }

    /** فرق الصورة كلها (خطوة ٣ بكسل عشان يبقى سريع). */
    private int changedAnywhere(Bitmap a, Bitmap b) {
        int count = 0;
        for (int y = 0; y < H; y += 3) {
            for (int x = 0; x < W; x += 3) {
                int p = a.getPixel(x, y), q = b.getPixel(x, y);
                int d = Math.abs(((p >> 16) & 0xFF) - ((q >> 16) & 0xFF))
                        + Math.abs(((p >> 8) & 0xFF) - ((q >> 8) & 0xFF))
                        + Math.abs((p & 0xFF) - (q & 0xFF));
                if (d > 30) count++;
            }
        }
        return count;
    }

    private int changedInBand(Bitmap a, Bitmap b, int centerY) {
        int count = 0;
        for (int y = Math.max(0, centerY - 40); y <= Math.min(H - 1, centerY + 40); y++) {
            for (int x = 0; x < W; x += 2) {
                int p = a.getPixel(x, y), q = b.getPixel(x, y);
                int d = Math.abs(((p >> 16) & 0xFF) - ((q >> 16) & 0xFF))
                        + Math.abs(((p >> 8) & 0xFF) - ((q >> 8) & 0xFF))
                        + Math.abs((p & 0xFF) - (q & 0xFF));
                if (d > 30) count++;
            }
        }
        return count;
    }

    @Test
    public void surahSeparatorCarriesNameAndRevelationAndAyahCount() throws Exception {
        Activity a = activity();

        MushafView on = view(a, true, true);
        float y = on.surahTitleYForTests();
        assertTrue("مفيش فاصل سورة في الصفحة " + PAGE, y > 0);
        on.scrollToForTests(y - H / 2f);
        Bitmap withMeta = shot(on, "mushaf-surah-title-on.png");

        MushafView off = view(a, false, true);
        off.scrollToForTests(y - H / 2f);
        Bitmap without = shot(off, "mushaf-surah-title-off.png");

        // النص اللي بيتكتب جاي من بيانات الفهرس، مش مكتوب في الكود
        assertEquals("بيانات السورة غلط", expectedMeta(a, "هود"), on.surahMetaForTests("هود"));
        assertTrue("اسم مش معروف لازم يرجع فاضي", on.surahMetaForTests("مش سورة").isEmpty());

        int changed = changedInBand(withMeta, without, H / 2);
        assertTrue("مفيش فرق في فاصل السورة: " + changed, changed > 300);
    }

    @Test
    public void separatorShowsInSinglePageModeToo() throws Exception {
        Activity a = activity();
        MushafView single = view(a, true, false);
        float y = single.surahTitleYForTests();
        assertTrue(y > 0);
        single.scrollToForTests(y - H / 2f);
        Bitmap withMeta = shot(single, "mushaf-surah-title-single-on.png");

        MushafView plain = view(a, false, false);
        plain.scrollToForTests(y - H / 2f);
        Bitmap without = shot(plain, "mushaf-surah-title-single-off.png");

        // وضع الصفحة الواحدة مابيسحبش، فالفاصل بيبقى في مكانه من غير تمرير:
        // بنقارن الصورة كلها بدل شريط ثابت
        int changed = changedAnywhere(withMeta, without);
        assertTrue("الفاصل مش ظاهر في وضع الصفحة الواحدة: " + changed, changed > 200);
    }
}
