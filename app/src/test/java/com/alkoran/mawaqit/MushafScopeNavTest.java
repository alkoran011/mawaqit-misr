package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * «التالي» و«السابق» جوه القراءة: على آخر صفحة في الجزء بيفتحوا الجزء اللي بعده
 * على طول، من غير رجوع للفهرس. وعلى آخر جزء في المصحف «التالي» مابيعملش حاجة.
 *
 * الاختبار بيقرأ حدود الأجزاء من بيانات المصحف نفسها (نفس اللي شاشة الفهرس بتقرأه).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h720dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafScopeNavTest {

    private static final int W = 1080;
    private static final int H = 2160;

    @After
    public void clear() {
        // الاختبارات بتشارك التفضيلات، فبننضّف النطاق بعد كل واحد
        QuranReader.clearScope(org.robolectric.RuntimeEnvironment.getApplication());
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void nextOnTheLastPageOfAJuzOpensTheNextJuz() throws Exception {
        MainActivity a = activity();
        int juz8 = firstPageOfJuz(a, 8);
        int juz9 = firstPageOfJuz(a, 9);
        int lastOf8 = juz9 - 1;

        openScope(a, juz8, lastOf8, "الجزء ٨", "j:8", lastOf8);
        View screen = a.visiblePageForTests();
        TextView next = findText(screen, "التالي");
        assertNotNull("زرار «التالي» مش موجود", next);
        assertEquals("«التالي» لازم يبقى شغال على آخر صفحة في الجزء", 1f, next.getAlpha(), 0.01f);
        shot(a, "mushaf-juz8-last-page.png");

        next.performClick();

        assertEquals("النطاق ماتغيّرش للجزء اللي بعده", "الجزء ٩", QuranReader.scopeLabel(a));
        assertEquals("أول صفحة في النطاق مش أول صفحة في الجزء ٩", juz9, QuranReader.scopeFirst(a));
        assertEquals("آخر صفحة في النطاق مش آخر صفحة في الجزء ٩",
                firstPageOfJuz(a, 10) - 1, QuranReader.scopeLast(a));
        assertEquals("مش واقف على أول صفحة في الجزء ٩", juz9, QuranReader.lastPage(a));
        assertNotNull("شريحة الصفحة مش بتقول الجزء ٩",
                findText(a.visiblePageForTests(), "الجزء ٩"));
        int[] start9 = Mushaf.juzStart(a, 9);
        int[] end9 = Mushaf.juzEnd(a, 9);
        assertEquals("بداية حدود الآيات ماتحدّثتش مع الجزء ٩",
                start9[0], QuranReader.scopeFromSurah(a));
        assertEquals(start9[1], QuranReader.scopeFromAyah(a));
        assertEquals(end9[0], QuranReader.scopeToSurah(a));
        assertEquals(end9[1], QuranReader.scopeToAyah(a));
        shot(a, "mushaf-juz9-first-page.png");
    }

    @Test
    public void prevOnTheFirstPageOfAJuzGoesBackToThePreviousJuz() throws Exception {
        MainActivity a = activity();
        int juz8 = firstPageOfJuz(a, 8);
        int juz9 = firstPageOfJuz(a, 9);

        openScope(a, juz9, firstPageOfJuz(a, 10) - 1, "الجزء ٩", "j:9", juz9);
        TextView prev = findText(a.visiblePageForTests(), "السابق");
        assertNotNull(prev);
        assertEquals("«السابق» لازم يبقى شغال على أول صفحة في الجزء", 1f, prev.getAlpha(), 0.01f);

        prev.performClick();

        assertEquals("النطاق ماتغيّرش للجزء اللي قبله", "الجزء ٨", QuranReader.scopeLabel(a));
        assertEquals(juz8, QuranReader.scopeFirst(a));
        assertEquals("مش واقف على آخر صفحة في الجزء ٨", juz9 - 1, QuranReader.lastPage(a));
    }

    @Test
    public void nextOnTheLastJuzOfTheMushafDoesNothing() throws Exception {
        MainActivity a = activity();
        int juz30 = firstPageOfJuz(a, 30);

        openScope(a, juz30, Mushaf.PAGES, "الجزء ٣٠", "j:30", Mushaf.PAGES);
        View screen = a.visiblePageForTests();
        TextView next = findText(screen, "التالي");
        assertNotNull(next);
        assertEquals("«التالي» لازم يبقى مطفي في آخر جزء", 0.35f, next.getAlpha(), 0.01f);

        next.performClick();

        assertEquals("آخر جزء: النطاق اتغيّر", "الجزء ٣٠", QuranReader.scopeLabel(a));
        assertEquals(Mushaf.PAGES, QuranReader.lastPage(a));
        shot(a, "mushaf-last-juz.png");
    }

    @Test
    public void nextOnTheLastSurahOfTheMushafDoesNothing() throws Exception {
        MainActivity a = activity();
        int first = Mushaf.pageOfSurah(a, 114);

        openScope(a, first, Mushaf.PAGES, "سورة الناس", "s:114", Mushaf.PAGES);
        TextView next = findText(a.visiblePageForTests(), "التالي");
        assertNotNull(next);
        assertEquals(0.35f, next.getAlpha(), 0.01f);
        next.performClick();
        assertEquals("آخر سورة: النطاق اتغيّر", "سورة الناس", QuranReader.scopeLabel(a));
    }

    // ------------------------------------------------------------------ helpers

    private void openScope(MainActivity a, int first, int last, String label, String key, int page) {
        QuranReader.setScope(a, first, last, label, key);
        QuranHub.setAyahScope(a, key);
        a.openMushafForTests(page);
    }

    /** أول صفحة في الجزء، من بيانات المصحف نفسها. */
    private static int firstPageOfJuz(MainActivity a, int juz) {
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            Mushaf.Page pg = Mushaf.page(a, p);
            if (pg != null && pg.juz == juz) return p;
        }
        return 0;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            if (t.getText() != null && t.getText().toString().contains(text)) return t;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** صورة الشاشة كاملة زي ما المستخدم شايفها: بنقيس الإطار بتاع النافذة نفسه. */
    private void shot(MainActivity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية", new File(dir, name).length() > 5000);
    }
}
