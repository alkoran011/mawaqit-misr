package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.io.FileOutputStream;

/**
 * صفحة المصحف زي المطبوع: ١٥ سطر، كل سطر ممتد من الهامش لليهامش، والصفحة بتطلع وتنزل
 * باللمس لما تكون أطول من الشاشة، والتكبير شغال معاها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafLayoutTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private MushafView render(Activity a, int page) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, page));
        FrameLayout parent = new FrameLayout(a);
        parent.addView(v, new FrameLayout.LayoutParams(W, H));
        parent.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, W, H);
        return v;
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private static void drag(MushafView v, float fromY, float toY) {
        long t = 1000;
        v.onTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, W / 2f, fromY, 0));
        float step = (toY - fromY) / 8f;
        float y = fromY;
        for (int i = 0; i < 8; i++) {
            y += step;
            t += 16;
            v.onTouchEvent(MotionEvent.obtain(1000, t, MotionEvent.ACTION_MOVE, W / 2f, y, 0));
        }
        v.onTouchEvent(MotionEvent.obtain(1000, t + 16, MotionEvent.ACTION_UP, W / 2f, toY, 0));
    }

    @Test
    public void everyLineRunsFromMarginToMargin() {
        Activity a = activity();
        for (int page : new int[]{1, 2, 42, 100, 604}) {
            MushafView v = render(a, page);
            float[] fill = v.lineFillForTests();
            int checked = 0;
            for (float f : fill) {
                if (f <= 0f) continue;
                checked++;
                assertTrue("سطر في صفحة " + page + " مش ممتد للآخر: " + f, f > 0.93f);
                assertTrue("سطر طالع بره الهامش في صفحة " + page + ": " + f, f < 1.02f);
            }
            assertTrue("صفحة " + page + " فيها سطور قليلة: " + checked, checked >= 5);
        }
    }

    /** زي المطبوع: النص واخد الصفحة من أولها لآخرها، مش متكدس فوق ولا سايب فراغ تحت. */
    private void assertPageIsFilled(MushafView v, int page) {
        assertTrue("بلوك النص في صفحة " + page + " واخد "
                        + Math.round(v.blockShareForTests() * 100) + "% من الصفحة بس",
                v.blockShareForTests() >= 0.75f);
        assertTrue("عدد السطور في صفحة " + page + " أكتر من ١٥: " + v.lineCountForTests(),
                v.lineCountForTests() <= 16);
        assertTrue("أول سطر في صفحة " + page + " بعيد عن الترويسة",
                v.blockTopForTests() - v.headHeightForTests() < 2f);
        assertTrue("آخر سطر في صفحة " + page + " بعيد عن التذييل: "
                        + (v.pageHeightForTests() - v.footHeightForTests()
                        - v.bottomOfLastLineForTests()),
                v.pageHeightForTests() - v.footHeightForTests()
                        - v.bottomOfLastLineForTests() < 2f);
    }

    @Test
    public void thePageIsFilledFromTopToBottom() {
        Activity a = activity();
        for (int page : new int[]{1, 2, 3, 42, 100, 604}) {
            MushafView v = render(a, page);
            assertPageIsFilled(v, page);
        }
    }

    @Test
    public void scrollingMovesWhatYouSee() throws Exception {
        Activity a = activity();
        MushafView v = render(a, 42);
        // على الحجم العادي الصفحة مالية الشاشة، والسكرول المتصل بيدي مساحة صفحة
        // كاملة للصفحة اللي بعدها
        assertEquals("مساحة السكرول لازم تسمح بصفحة كاملة تحت الحالية",
                H, v.maxScrollYForTests(), H * 0.05f);
        assertEquals("الصفحة بتبدأ من فوق", 0f, v.scrollYForTests(), 1f);

        v.setZoom(1.8f);
        assertTrue("الصفحة المكبّرة لازم تبقى أطول من الشاشة: "
                        + v.maxScrollYForTests(),
                v.maxScrollYForTests() > H * 0.2f);
        assertEquals("الزحزحة لازم تبدأ من فوق", 0f, v.scrollYForTests(), 1f);

        // السحب لفوق بيمشي في الصفحة، ومش بيقلّبها
        drag(v, 1700f, 900f);
        assertTrue("السحب لفوق ما زحزحش الصفحة: " + v.scrollYForTests(),
                v.scrollYForTests() > 100f);
        assertEquals("السحب لفوق قلّب الصفحة بدل ما يزحزحها", 42, v.pageNumber());
        shot(v, "mushaf-42-scrolled.png");

        // السحب لتحت بيرجّع لفوق
        float before = v.scrollYForTests();
        drag(v, 900f, 1600f);
        assertTrue("السحب لتحت ما رجّعش الصفحة لفوق", v.scrollYForTests() < before);
    }

    @Test
    public void zoomAndScrollWorkTogether() {
        Activity a = activity();
        MushafView v = render(a, 42);
        v.setZoom(1.55f);
        drag(v, 1700f, 900f);
        assertTrue(v.scrollYForTests() > 50f);
        v.setZoom(1f);
        assertEquals("الرجوع للحجم العادي لازم يرجّع الصفحة لأولها", 0f, v.scrollYForTests(), 1f);
        assertEquals("الصفحة اتغيرت مع التكبير", 42, v.pageNumber());
    }

    @Test
    public void theAyahMarkIsARosetteWithItsNumber() throws Exception {
        Activity a = activity();
        MushafView v = render(a, 42);
        assertNotNull(v);
        // الصفحة فيها علامات آيات: ٢٥٣ و٢٥٤ و٢٥٥ و٢٥٦
        assertTrue(v.showsAyah("2:255"));
        shot(v, "mushaf-42-page.png");
        v.setZoom(2.2f);
        shot(v, "mushaf-42-zoom.png");
    }

    @Test
    public void tappingStillFindsTheAyahWhileZoomed() {
        Activity a = activity();
        final String[] hit = {null};
        MushafView v = render(a, 42);
        v.setListener(new MushafView.Listener() {
            @Override public void onAyah(String ayah) { hit[0] = ayah; }
            @Override public void onSwipe(boolean next) { }
        });
        v.setZoom(1.55f);
        long t = 1000;
        for (int y = 300; y < H - 300 && hit[0] == null; y += 30) {
            v.onTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, W / 2f, y, 0));
            v.onTouchEvent(MotionEvent.obtain(t, t + 20, MotionEvent.ACTION_UP, W / 2f, y, 0));
            t += 100;
        }
        assertNotNull("اللمس على كلمة مكبّرة ما جابش آية", hit[0]);
        assertTrue(hit[0].startsWith("2:"));
    }

    /** كل صفحات المصحف الـ٦٠٤ بنفس المعيار، مش صفحة واحدة. */
    @Test
    public void everyPageOfTheMushafUsesTheSameStandard() {
        Activity a = activity();
        for (int page = 1; page <= 604; page += 29) {
            MushafView v = render(a, page);
            assertPageIsFilled(v, page);
            float[] fill = v.lineFillForTests();
            for (float f : fill) {
                if (f <= 0f) continue;
                assertTrue("سطر مش ممتد في صفحة " + page + ": " + f, f > 0.93f);
                assertTrue("سطر طالع بره الهامش في صفحة " + page + ": " + f, f < 1.02f);
            }
            assertTrue("صفحة " + page + " مفيهاش آيات", v.showsAyah(v.firstAyahForTests()));
        }
    }

    @Test
    public void threePagesFromDifferentPlaces() throws Exception {
        Activity a = activity();
        for (int page : new int[]{1, 2, 3, 42, 293, 604}) {
            MushafView v = render(a, page);
            shot(v, "mushaf-" + page + "-page.png");
        }
    }

    /** السطور بتيجي من بيانات المصحف سطر بسطر، مش من إعادة تدفق الكلمات على عرض الشاشة. */
    @Test
    public void everyLineComesFromTheMushafData() {
        Activity a = activity();
        for (int page : new int[]{1, 2, 3, 100, 604}) {
            MushafView v = render(a, page);
            Mushaf.Page p = Mushaf.page(a, page);
            List<String> expected = new ArrayList<>();
            for (Mushaf.Line line : p.lines) {
                if (line.title != null) {
                    expected.add("");
                } else if (line.bismillah != null) {
                    expected.add(line.bismillah);
                } else if (!line.words.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (Mushaf.Word word : line.words) {
                        if (sb.length() > 0) sb.append(' ');
                        sb.append(word.text);
                    }
                    expected.add(sb.toString());
                }
            }
            String[] got = v.rowTextsForTests();
            assertEquals("عدد السطور في صفحة " + page, expected.size(), got.length);
            for (int i = 0; i < expected.size(); i++) {
                assertEquals("سطر " + (i + 1) + " في صفحة " + page,
                        expected.get(i), got[i]);
            }
        }
    }

    /** اسم السورة في شريط الترويسة بس، مش مرسوم تاني جوه بلوك النص. */
    @Test
    public void theSurahNameIsNotDrawnTwice() {
        Activity a = activity();
        for (int page : new int[]{1, 2, 604}) {
            MushafView v = render(a, page);
            Mushaf.Page p = Mushaf.page(a, page);
            List<String> names = new ArrayList<>();
            for (String name : p.surahNames.split(" · ")) {
                if (!name.trim().isEmpty()) names.add(name.trim());
            }
            assertTrue("صفحة " + page + " من غير اسم سورة", !names.isEmpty());
            for (String row : v.rowTextsForTests()) {
                for (String name : names) {
                    assertTrue("اسم السورة «" + name + "» مرسوم جوه النص في صفحة " + page,
                            !row.contains(name));
                }
            }
        }
    }
}
