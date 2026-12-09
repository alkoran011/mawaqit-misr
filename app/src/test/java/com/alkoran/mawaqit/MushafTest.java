package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs the real reader code: the layout asset, the page view, the mark and the last page.
 * The PNGs it writes are drawn by the app's own view, not by a mock.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MushafView render(int page, String mark) {
        return render(page, mark, W, H);
    }

    private MushafView render(int page, String mark, int w, int h) {
        Context c = ctx();
        MushafView v = new MushafView(c);
        v.setPage(Mushaf.page(c, page));
        v.setBookmark(mark);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        return v;
    }

    private void shot(View v, String name) throws Exception {
        shot(v, name, W, H);
    }

    private void shot(View v, String name, int w, int h) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        v.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    @Test
    public void everyPageHasItsLinesAndItsText() {
        Context c = ctx();
        Mushaf.load(c);
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            Mushaf.Page page = Mushaf.page(c, p);
            assertEquals("page " + p, p, page.number);
            assertTrue("page " + p + " has no lines", page.lines.size() >= 8);
            assertTrue("page " + p + " is taller than 16 lines", page.lines.size() <= 16);
            int words = 0;
            for (Mushaf.Line line : page.lines) words += line.words.size();
            assertTrue("page " + p + " is empty", words > 0);
            assertTrue("page " + p + " has no juz", page.juz >= 1 && page.juz <= 30);
        }
        assertEquals("all 604 pages", 604, Mushaf.PAGES);
    }

    @Test
    public void tappingAPageFindsTheAyahUnderTheFinger() {
        final List<String> hits = new ArrayList<>();
        MushafView v = render(2, null);
        v.setListener(new MushafView.Listener() {
            @Override public void onAyah(String ayah) { hits.add(ayah); }
            @Override public void onSwipe(boolean next) { }
        });
        long now = 1000;
        for (int y = 200; y < H - 200; y += 40) {
            v.onTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, W / 2f, y, 0));
            v.onTouchEvent(MotionEvent.obtain(now, now + 20, MotionEvent.ACTION_UP, W / 2f, y, 0));
            now += 100;
        }
        assertFalse("no word was hit", hits.isEmpty());
        Set<String> distinct = new HashSet<>(hits);
        for (String a : distinct) {
            assertTrue("unexpected ayah " + a, a.startsWith("2:"));
        }
        assertTrue("page 2 should offer at least three ayat, got " + distinct, distinct.size() >= 3);
    }

    @Test
    public void swipeMovesToTheNextPage() {
        final boolean[] next = {false};
        MushafView v = render(2, null);
        v.setListener(new MushafView.Listener() {
            @Override public void onAyah(String ayah) { }
            @Override public void onSwipe(boolean n) { next[0] = n; }
        });
        v.onTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 300, 900, 0));
        v.onTouchEvent(MotionEvent.obtain(0, 100, MotionEvent.ACTION_UP, 900, 910, 0));
        assertTrue("a rightward swipe is the next page in a right-to-left book", next[0]);
    }

    @Test
    public void markAndLastPageAreKept() {
        Context c = ctx();
        QuranReader.setLastPage(c, 77);
        QuranReader.setMark(c, "4:1", 77);
        assertEquals(77, QuranReader.lastPage(c));
        assertEquals("4:1", QuranReader.mark(c));
        assertEquals(77, QuranReader.markPage(c));
        assertTrue(QuranReader.markLabel(c).contains("النساء"));

        // the same store the app reads after a restart
        int stored = c.getSharedPreferences("mawaqit", Context.MODE_PRIVATE).getInt("mushaf_page", 0);
        assertEquals(77, stored);

        QuranReader.clearMark(c);
        assertNull(QuranReader.mark(c));

        QuranReader.setLastPage(c, 604);
        assertEquals(604, QuranReader.lastPage(c));
    }

    @Test
    public void tafsirTextIsCleanedAndKeptOnTheDevice() throws Exception {
        Context c = ctx();
        TafsirText.setLoaderForTests((s, surah, ayah) ->
                "<p>قوله تعالى: <span>الله لا إله إلا هو</span></p><p>الحي القيوم</p>");
        try {
            String t = TafsirText.load(c, TafsirSources.IBN_KATHIR, 2, 255);
            assertFalse("مفيش نص تفسير", t.isEmpty());
            assertFalse("وسوم HTML فضلت", t.contains("<"));
            assertTrue("الفقرة اتلخبطت", t.contains("\n"));
        } finally {
            TafsirText.clearLoaderForTests();
        }
    }

    @Test
    public void screenshotsOfRealPages() throws Exception {
        shot(render(2, null), "mushaf-page-2.png");
        shot(render(604, null), "mushaf-page-604.png");
        shot(render(77, "4:1"), "mushaf-page-77-marked.png");
        shot(render(100, null), "mushaf-page-100.png");
        shot(render(3, null), "mushaf-page-3.png");
        // صفحة فيها العلامة ۟ فوق ياء (وَمَلَإِي۟هِۦ) — للتدقيق البصري على محاذاة العلامة
        shot(render(163, null), "mushaf-page-163.png");
    }

    @Test
    @Config(sdk = 34, qualifiers = "night-xxhdpi")
    public void thePageIsDarkAtNightAndLightByDay() throws Exception {
        MushafView night = render(2, null);
        shot(night, "mushaf-page-2-night.png");
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        night.draw(new Canvas(bmp));
        int corner = bmp.getPixel(2, H - 2);
        assertTrue("صفحة الليل لازم تكون غامقة", ((corner >> 16) & 0xFF) < 60
                && ((corner >> 8) & 0xFF) < 60 && (corner & 0xFF) < 60);
    }

    @Test
    public void noLineRunsPastTheLeftMargin() throws Exception {
        for (int page : new int[]{1, 2, 3, 77, 100, 604}) {
            MushafView v = render(page, null);
            Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(bmp));
            int ink = 0;
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < 20; x++) {
                    int p = bmp.getPixel(x, y);
                    int sum = ((p >> 16) & 0xFF) + ((p >> 8) & 0xFF) + (p & 0xFF);
                    if (sum < 300) ink++;
                }
            }
            assertEquals("سطر خارج هامش الصفحة " + page, 0, ink);
        }
    }

    @Test
    public void thePageIsOneCreamSheetInDayMode() throws Exception {
        MushafView day = render(2, null);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        day.draw(new Canvas(bmp));
        // ورقة كريمية واحدة من الحرف للحرف: نفس اللون في الأربع كورنر
        int c1 = bmp.getPixel(2, H - 2), c2 = bmp.getPixel(W - 3, H - 2);
        int c3 = bmp.getPixel(2, 2), c4 = bmp.getPixel(W - 3, 2);
        assertEquals("الورقة مش لون واحد (تحت يمين)", c1, c2);
        assertEquals("الورقة مش لون واحد (فوق يمين)", c1, c3);
        assertEquals("الورقة مش لون واحد (فوق شمال)", c1, c4);
        assertEquals("لون الورقة النهار مش كريمي", 0xFFF1E6C9, c1);
        // الحبر لازم يبان على الورقة: أغمق بكتير من لونها
        int ink = 0;
        for (int y = H / 3; y < 2 * H / 3; y += 3) {
            for (int x = W / 4; x < 3 * W / 4; x += 3) {
                int p = bmp.getPixel(x, y);
                int lum = (((p >> 16) & 0xFF) + ((p >> 8) & 0xFF) + (p & 0xFF)) / 3;
                if (lum < 120) ink++;
            }
        }
        assertTrue("الصفحة مفيهاش حبر كفاية: " + ink, ink > 200);
    }

    @Test
    @Config(sdk = 34, qualifiers = "w360dp-h640dp-mdpi")
    public void aSmallPhoneGetsTheWholePageToo() throws Exception {
        int w = 360, h = 640;
        MushafView v = render(77, "4:1", w, h);
        shot(v, "mushaf-small-360x640.png", w, h);
        // no letter may reach the bottom edge of the screen
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        v.draw(canvas);
        int textInk = 0;
        // the gold frame runs along the page edge and is not a letter: only dark ink counts
        for (int y = h - 5; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = bmp.getPixel(x, y);
                int sum = ((p >> 16) & 0xFF) + ((p >> 8) & 0xFF) + (p & 0xFF);
                if (sum < 300) textInk++;
            }
        }
        assertEquals("a line is cut at the bottom edge", 0, textInk);
    }

    @Test
    @Config(sdk = 34, qualifiers = "w360dp-h640dp-mdpi")
    public void zoomMakesASmallPageReadable() throws Exception {
        int w = 360, h = 640;
        MushafView v = render(77, null, w, h);
        v.setZoom(1.8f);
        assertEquals(1.8f, v.zoom(), 0.01f);
        shot(v, "mushaf-small-zoomed.png", w, h);
        v.setZoom(1f);
        assertEquals(1f, v.zoom(), 0.01f);
    }

    @Test
    public void juzNumbersMatchThePrintedMushaf() {
        Context c = ctx();
        int[] expectPage = {1, 22, 42, 62, 77, 82, 604};
        int[] expectJuz = {1, 2, 3, 3, 4, 5, 30};
        for (int i = 0; i < expectPage.length; i++) {
            assertEquals("page " + expectPage[i], expectJuz[i], Mushaf.page(c, expectPage[i]).juz);
        }
        int last = 0;
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            int juz = Mushaf.page(c, p).juz;
            assertTrue("juz goes backwards at page " + p, juz >= last);
            last = juz;
        }
        assertEquals(30, last);
    }
}
