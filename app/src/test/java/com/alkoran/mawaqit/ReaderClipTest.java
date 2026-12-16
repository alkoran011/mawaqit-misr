package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * حدود الآيات: الصفحة اللي في أول النطاق وآخر النطاق بيتقص منها اللي برّه السورة أو
 * الجزء المختار، والحزب والربع بيتغيّروا مع موضع القراءة جوه الصفحة نفسها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReaderClipTest {

    private static final int W = 1080, H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    /* ---------- أدوات ---------- */

    private static MushafView findView(View v) {
        if (v instanceof MushafView) return (MushafView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                MushafView hit = findView(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void collectTexts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTexts(g.getChildAt(i), out);
        }
    }

    private MainActivity open(int page) {
        QuranReader.setLastPage(ctx(), page);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        a.openMushafForTests(page);
        // الشاشة بتتبني على الـmain looper: بنخليه يخلص قبل القياس والرسم،
        // وإلا الصورة بتطلع من حالة قديمة (شريحة فاضية).
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return a;
    }

    /** نفس اللي الفهرس بيعمله: حدود سورة أو جزء بالسورة والآية. */
    private void applyAyahScope(String key) {
        if (key.startsWith("s:")) {
            int surah = Integer.parseInt(key.substring(2));
            int n = Mushaf.ayahCount(ctx(), surah);
            QuranReader.setAyahScope(ctx(), surah, 1, surah, n);
        } else {
            int juz = Integer.parseInt(key.substring(2));
            int[] start = Mushaf.juzStart(ctx(), juz);
            int[] end = Mushaf.juzEnd(ctx(), juz);
            QuranReader.setAyahScope(ctx(), start[0], start[1], end[0], end[1]);
        }
    }

    private static int[] key(String ayah) {
        String[] p = ayah.split(":");
        return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
    }

    private static boolean before(String a, int s, int y) {
        int[] k = key(a);
        return k[0] < s || (k[0] == s && k[1] < y);
    }

    private static boolean after(String a, int s, int y) {
        int[] k = key(a);
        return k[0] > s || (k[0] == s && k[1] > y);
    }

    /** آخر آية في صفحة، من بيانات المصحف نفسها. */
    private static String lastAyah(Context c, int page) {
        String last = null;
        for (Mushaf.Line ln : Mushaf.page(c, page).lines) {
            for (Mushaf.Word w : ln.words) if (w.ayah != null) last = w.ayah;
        }
        return last;
    }

    private static void shot(View root, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        root.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        File out = new File(dir, name);
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue("الصورة فاضية: " + name, out.length() > 5000);
    }

    /* ---------- الاختبارات ---------- */

    /** سورة قصيرة في صفحة مشتركة (النصر: ٣ آيات في صفحة ٦٠٤ مع الإخلاص والفلق والناس). */
    @Test
    public void shortSurahOnSharedPageShowsOnlyItsOwnVerses() throws Exception {
        int count = Mushaf.ayahCount(ctx(), 110);
        assertTrue("عدد آيات النصر لازم يكون ٣", count == 3);
        int page = Mushaf.pageOfSurah(ctx(), 110);
        int lastPage = Mushaf.pageOfAyah(ctx(), 110, count);
        assertTrue("صفحة آخر آية في النصر مش معروفة", lastPage >= page);
        QuranReader.setScope(ctx(), page, lastPage, "سورة النصر");
        applyAyahScope("s:110");

        MainActivity a = open(page);
        View root = a.getWindow().getDecorView();
        MushafView view = findView(root);
        assertNotNull("مش لاقي شاشة المصحف", view);

        List<String> drawn = view.drawnAyahsForTests();
        assertTrue("الصفحة مرسمتش أي آية", drawn.size() > 0);
        for (String ayah : drawn) {
            assertEquals("فيه آية من سورة تانية على صفحة النصر: " + ayah,
                    "110", ayah.split(":")[0]);
        }
        assertTrue("آخر آية في النصر مش ظاهرة", drawn.contains("110:3"));
        assertEquals("أول آية ظاهرة لازم تكون أول آية في النطاق", "110:1", drawn.get(0));
        // مفيش أثر لكلمة اتشالت: ولا علامة آية ولا نقطة تشكيل معلّقة في الفراغ
        List<String> placed = view.placedAyahsForTests();
        assertTrue("مفيش أي مكان اتبنى للآيات", placed.size() > 0);
        for (String ayah : placed) {
            assertEquals("أثر آية برّه النطاق على الصفحة: " + ayah,
                    "110", ayah.split(":")[0]);
        }
        assertEquals("الصفحة الوحيدة في النطاق", page, view.rangeFirstForTests());
        assertEquals("الصفحة الوحيدة في النطاق", page, view.rangeLastForTests());
        shot(root, "reader-clip-surah-110.png");
    }

    /** حدود الجزء ٨: أول صفحة فيها لازم تبدأ من أول آية في الجزء، مش من آيات الجزء ٧. */
    @Test
    public void juzBoundaryPageStartsWithTheJuzFirstVerse() throws Exception {
        int[] start = Mushaf.juzStart(ctx(), 8);
        int[] end = Mushaf.juzEnd(ctx(), 8);
        assertNotNull("مفيش حدود للجزء ٨", start);
        int firstPage = Mushaf.pageOfAyah(ctx(), start[0], start[1]);
        int lastPage = Mushaf.pageOfAyah(ctx(), end[0], end[1]);
        assertTrue("صفحة بداية الجزء ٨ مش معروفة", firstPage > 0);
        assertTrue("صفحة نهاية الجزء ٨ مش معروفة", lastPage >= firstPage);

        QuranReader.setScope(ctx(), firstPage, lastPage, "الجزء ٨");
        applyAyahScope("j:8");

        MainActivity a = open(firstPage);
        View root = a.getWindow().getDecorView();
        MushafView view = findView(root);
        assertNotNull(view);
        List<String> drawn = view.drawnAyahsForTests();
        assertTrue("صفحة بداية الجزء ٨ مرسمتش أي آية", drawn.size() > 0);
        for (String ayah : drawn) {
            assertTrue("آية من الجزء اللي قبل على صفحة بداية الجزء ٨: " + ayah,
                    !before(ayah, start[0], start[1]));
            assertTrue("آية من الجزء اللي بعد على صفحة بداية الجزء ٨: " + ayah,
                    !after(ayah, end[0], end[1]));
        }
        String first = start[0] + ":" + start[1];
        assertEquals("أول آية في الجزء ٨ لازم تكون أول آية ظاهرة", first, drawn.get(0));
        shot(root, "reader-clip-juz-8-start.png");
    }

    /** آخر صفحة في النطاق كذلك: مفيش آية من السورة أو الجزء اللي بعده. */
    @Test
    public void lastPageOfScopeStopsAtItsLastVerse() throws Exception {
        int[] start = Mushaf.juzStart(ctx(), 8);
        int[] end = Mushaf.juzEnd(ctx(), 8);
        int firstPage = Mushaf.pageOfAyah(ctx(), start[0], start[1]);
        int lastPage = Mushaf.pageOfAyah(ctx(), end[0], end[1]);
        QuranReader.setScope(ctx(), firstPage, lastPage, "الجزء ٨");
        applyAyahScope("j:8");

        MainActivity a = open(lastPage);
        View root = a.getWindow().getDecorView();
        MushafView view = findView(root);
        assertNotNull(view);
        List<String> drawn = view.drawnAyahsForTests();
        assertTrue("آخر صفحة في الجزء ٨ مرسمتش أي آية", drawn.size() > 0);
        for (String ayah : drawn) {
            assertTrue("آية بعد آخر آية في الجزء ٨: " + ayah,
                    !after(ayah, end[0], end[1]));
        }
        String last = end[0] + ":" + end[1];
        assertEquals("آخر آية في الجزء ٨ لازم تكون آخر آية ظاهرة",
                last, drawn.get(drawn.size() - 1));
        shot(root, "reader-clip-juz-8-end.png");
    }

    /** الشريحة العلوية: الحزب والربع بيتغيّروا مع موضع القراءة جوه نفس الصفحة. */
    @Test
    public void quarterFollowsReadingPositionInsideOnePage() throws Exception {
        QuranReader.clearScope(ctx());
        int page = 0;
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            String first = Mushaf.firstAyah(Mushaf.page(ctx(), p));
            String last = lastAyah(ctx(), p);
            if (first == null || last == null) continue;
            if (Mushaf.rubOfAyah(ctx(), first) != Mushaf.rubOfAyah(ctx(), last)) {
                page = p;
                break;
            }
        }
        assertTrue("مفيش صفحة بيبدأ فيها ربع في نصها", page > 0);

        MainActivity a = open(page);
        View root = a.getWindow().getDecorView();
        MushafView view = findView(root);
        assertNotNull(view);

        Set<String> quarters = new LinkedHashSet<>();
        List<String> chips = new ArrayList<>();
        float step = Math.max(1f, view.lineHForTests());
        for (float y = 0; y < step * 16f; y += step) {
            view.scrollToForTests(y);
            collectTexts(a.getWindow().getDecorView(), chips);
            for (String t : chips) {
                int i = t.indexOf("• ر ");
                if (i >= 0) quarters.add(t.substring(i, Math.min(t.length(), i + 6)));
            }
            chips.clear();
        }
        assertTrue("الربع ما اتغيّرش جوه الصفحة: " + quarters, quarters.size() >= 2);
        view.scrollToForTests(0);
        shot(a.getWindow().getDecorView(), "reader-quarter-page-" + page + ".png");
    }

    /** الشريحة اللي فوق لازم تظهر بالنص الكامل على صفحة محدَّدة (مش باج فاضي). */
    @Test
    public void headerChipIsVisibleAndFullOnScopedPage() throws Exception {
        int page = Mushaf.pageOfSurah(ctx(), 110);
        QuranReader.setScope(ctx(), page, page, "سورة النصر");
        applyAyahScope("s:110");
        MainActivity a = open(page);
        View root = a.getWindow().getDecorView();
        List<String> all = new ArrayList<>();
        collectTexts(root, all);
        String chip = null;
        for (String t : all) {
            if (t.contains("/") && t.contains("• الجزء")) { chip = t; break; }
        }
        assertNotNull("شريحة الصفحة مش موجودة على صفحة محدَّدة: " + all, chip);
        assertTrue("الشريحة مش فيها الحزب: " + chip, chip.contains("• ح "));
        assertTrue("الشريحة مش فيها الربع: " + chip, chip.contains("• ر "));
        assertTrue("الشريحة مش فيها اسم السورة: " + chip, chip.contains("النصر"));
        // والعنوان لازم يفضل موجود في نفس الصف
        boolean title = false;
        for (String t : all) if ("المصحف".equals(t)) title = true;
        assertTrue("عنوان الشاشة مش موجود: " + all, title);
        shot(root, "reader-header-chip-110.png");
    }

    /** الحزب والربع في الشريحة يطابقوا hizb.json لأول آية ظاهرة، في ٥ مواضع. */
    @Test
    public void headerNumbersMatchTheVisibleAyahAtFivePositions() throws Exception {
        QuranReader.clearScope(ctx());
        MainActivity a = open(142);
        View root = a.getWindow().getDecorView();
        MushafView view = findView(root);
        assertNotNull(view);
        float step = Math.max(1f, view.lineHForTests());
        int checked = 0;
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            view.scrollToForTests(step * i);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            String ayah = view.firstVisibleAyah();
            assertNotNull("مفيش آية ظاهرة عند الموضع " + i, ayah);
            int hizb = Mushaf.hizbOfAyah(ctx(), ayah);
            int rub = Mushaf.rubOfAyah(ctx(), ayah);
            int quarter = rub > 0 ? ((rub - 1) % 4) + 1 : 0;
            assertTrue("الآية " + ayah + " مش في جدول الأحزاب", hizb > 0 && quarter > 0);
            String chip = null;
            List<String> all = new ArrayList<>();
            collectTexts(root, all);
            for (String t : all) if (t.contains("/") && t.contains("• ح ")) { chip = t; break; }
            assertNotNull("مفيش شريحة عند الموضع " + i, chip);
            String wantHizb = "• ح " + Mushaf.arabic(hizb);
            String wantRub = "• ر " + Mushaf.arabic(quarter);
            assertTrue("الحزب مش مطابق لأول آية ظاهرة (" + ayah + "): " + chip,
                    chip.contains(wantHizb));
            assertTrue("الربع مش مطابق لأول آية ظاهرة (" + ayah + "): " + chip,
                    chip.contains(wantRub));
            seen.add(ayah + "=" + wantHizb + "/" + wantRub);
            checked++;
        }
        System.out.println("AUDIT هيدر مواضع: " + seen);
        assertEquals(5, checked);
        view.scrollToForTests(0);
        shot(a.getWindow().getDecorView(), "reader-header-positions.png");
    }

    /** الشريحة على صفحة محدَّدة بتعرض اسم السورة المختارة بس، مش سور الصفحة التانية. */
    @Test
    public void headerChipNamesOnlyTheSelectedSurah() throws Exception {
        int count = Mushaf.ayahCount(ctx(), 110);
        int page = Mushaf.pageOfSurah(ctx(), 110);
        int lastPage = Mushaf.pageOfAyah(ctx(), 110, count);
        QuranReader.setScope(ctx(), page, lastPage, "سورة النصر");
        applyAyahScope("s:110");
        MainActivity a = open(page);
        List<String> all = new ArrayList<>();
        collectTexts(a.getWindow().getDecorView(), all);
        String chip = null;
        for (String t : all) if (t.contains("/") && t.contains("• الجزء")) { chip = t; break; }
        assertNotNull("مفيش شريحة: " + all, chip);
        assertTrue("اسم السورة المختارة مش في الشريحة: " + chip, chip.contains("النصر"));
        assertTrue("شريحة السورة المختارة فيها اسم سورة تانية: " + chip,
                !chip.contains("الكافرون") && !chip.contains("المسد"));
        shot(a.getWindow().getDecorView(), "reader-header-chip-only-surah.png");
    }

    /** جدول الأحزاب هو مصدر حدود الجزء: الجزء ٨ يبدأ من بداية الحزب ١٥. */
    @Test
    public void juzLimitsComeFromTheHizbTable() throws Exception {
        JSONObject o = new JSONObject(ContentUi.read(ctx(), "content/hizb.json"));
        JSONArray h = o.getJSONArray("hizb");
        int[] start = Mushaf.juzStart(ctx(), 8);
        assertEquals("بداية الجزء ٨ مش بداية الحزب ١٥",
                h.getJSONObject(14).getInt("surah"), start[0]);
        assertEquals("بداية الجزء ٨ مش بداية الحزب ١٥",
                h.getJSONObject(14).getInt("ayah"), start[1]);
        int[] end = Mushaf.juzEnd(ctx(), 8);
        int[] nextStart = Mushaf.juzStart(ctx(), 9);
        assertEquals("نهاية الجزء ٨ لازم تكون قبل بداية الجزء ٩",
                nextStart[0], end[0]);
        assertEquals("نهاية الجزء ٨ لازم تكون قبل بداية الجزء ٩",
                nextStart[1] - 1, end[1]);
    }
}
