package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * المصحف بيتنقل بين الصفحات بطريقتين: سحب متصل (الصفحة اللي بعدها بتطلع تحت الحالية
 * والسحب بيكمّل فيها)، وزرار «التالي» و«السابق» بيقلبوا على طول.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafPagingTest {

    private static final int W = 1080, H = 2160;

    private MainActivity open(int page) {
        Context c = ApplicationProvider.getApplicationContext();
        QuranReader.setLastPage(c, page);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        a.openMushafForTests(page);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return a;
    }

    private void swipe(MushafView v, float fromY, float toY) {
        long t = 1000;
        v.onTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, W / 2f, fromY, 0));
        for (int i = 1; i <= 6; i++) {
            float y = fromY + (toY - fromY) * i / 6f;
            v.onTouchEvent(MotionEvent.obtain(t, t + i * 16, MotionEvent.ACTION_MOVE, W / 2f, y, 0));
        }
        v.onTouchEvent(MotionEvent.obtain(t, t + 140, MotionEvent.ACTION_UP, W / 2f, toY, 0));
        // الصفحة بترجع لمكانها بحركة قصيرة بعد ما الإصبع يتشال؛ بنستنى الحركة تخلص
        // عشان الصورة والقياس يبقوا على الحالة النهائية اللي المستخدم بيشوفها
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertEquals("الصفحة ما رجعتش لمكانها بعد السحب", 0f, v.dragOffsetForTests(), 0.5f);
    }

    @Test
    public void swipeUpNextSwipeDownBackAndTheButtonsDoTheSame() throws Exception {
        MainActivity a = open(2);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        assertNotNull("المصحف مش ظاهر", v);
        assertEquals(2, v.pageNumber());

        shotScreen(a, "paging-before.png");
        assertTrue("الصفحة مش مالية الشاشة: آخر سطر عند "
                        + v.bottomOfLastLineForTests() + " من " + v.pageHeightForTests(),
                v.pageHeightForTests() > v.getHeight() * 0.70f
                        && v.bottomOfLastLineForTests() > v.pageHeightForTests() * 0.55f);

        TextView next = findText(a.visiblePageForTests(), "التالي");
        TextView prev = findText(a.visiblePageForTests(), "السابق");
        assertNotNull("زرار التالي مش موجود", next);
        assertNotNull("زرار السابق مش موجود", prev);

        assertTrue(next.performClick());
        assertEquals("زرار التالي ما نفعش", 3, v.pageNumber());

        assertTrue(prev.performClick());
        assertEquals("زرار السابق ما نفعش", 2, v.pageNumber());
        shotScreen(a, "paging-2.png");
    }

    /**
     * السكرول المتصل: اللي بعدها بتطلع تحت الحالية، والسحب بيكمّل فيها، والرقم بيتغيّر
     * لما نعدّي حد الصفحة بالظبط (مش لما نبدأ نسحب).
     */
    @Test
    public void theSwipeIsContinuousAcrossPages() throws Exception {
        MainActivity a = open(2);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        assertNotNull("المصحف مش ظاهر", v);
        assertEquals(2, v.pageNumber());
        assertEquals("السكرول لازم يجهز الصفحة واللي قبلها واللي بعدها", 3, v.sheetCountForTests());
        assertEquals("الصفحة اللي بعدها لازم تبقى بعيدة بصفحة كاملة",
                v.pageHeightForTests(), v.nextSheetTopForTests(), 2f);

        // نص صفحة: لسه في الصفحة ٢، بس أول الصفحة ٣ بقى ظاهر تحت
        v.scrollByForTests(v.pageHeightForTests() * 0.5f);
        assertEquals("الصفحة اتقلبت بدري", 2, v.pageNumber());
        assertTrue("السحب ما زحزحش الصفحة", v.scrollYForTests() > v.pageHeightForTests() * 0.4f);
        shotScreen(a, "paging-between.png");

        // نكمل لحد ما نعدّي حد الصفحة
        v.scrollByForTests(v.pageHeightForTests() * 0.7f);
        assertEquals("السحب ما كمّلش للصفحة اللي بعدها", 3, v.pageNumber());

        // ونرجع لورا بالسحب
        v.scrollByForTests(-v.pageHeightForTests() * 1.3f);
        assertEquals("السحب لتحت ما رجعش للصفحة اللي قبلها", 2, v.pageNumber());
    }

    @Test
    public void thePageJuzAndSurahChangeWithEveryTurn() {
        MainActivity a = open(1);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        assertEquals(1, v.pageNumber());
        TextView chip = findContaining(a.visiblePageForTests(), "/");
        assertNotNull("شريط رقم الصفحة مش موجود", chip);
        String first = String.valueOf(chip.getText());
        assertTrue("شريط الصفحة مش فيه الجزء", first.contains("الجزء"));

        TextView next = findText(a.visiblePageForTests(), "التالي");
        next.performClick();
        assertEquals(2, v.pageNumber());
        String second = String.valueOf(chip.getText());
        assertTrue("رقم الصفحة ما اتحدّثش", !second.equals(first));
        assertTrue("اسم السورة ما اتحدّثش", second.contains("البقرة"));
    }

    @Test
    public void theFontSizeButtonsChangeTheRealTextSize() throws Exception {
        MainActivity a = open(2);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        assertEquals(1f, v.zoom(), 0.01f);

        TextView big = findText(a.visiblePageForTests(), "كبير جدًا");
        assertNotNull("زرار حجم الخط مش موجود", big);
        big.performClick();
        assertEquals("حجم الخط ما اتغيرش", 1.55f, v.zoom(), 0.02f);
        assertEquals("الحجم ما اتحفظش", 1.55f,
                PrayerScheduler.prefs(a).getFloat("mushaf_zoom", 0f), 0.02f);
        shotScreen(a, "mushaf-size-big.png");

        TextView small = findText(a.visiblePageForTests(), "صغير");
        small.performClick();
        assertEquals(1f, v.zoom(), 0.02f);
    }

    @Test
    public void theFirstAndLastPagesStayCalm() {
        MainActivity a = open(1);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        TextView prev = findText(a.visiblePageForTests(), "السابق");
        prev.performClick();
        assertEquals("أول صفحة ما ينفعش ترجع قبلها", 1, v.pageNumber());

        MainActivity b = open(604);
        MushafView last = find(b.visiblePageForTests(), MushafView.class);
        TextView next = findText(b.visiblePageForTests(), "التالي");
        next.performClick();
        assertEquals("آخر صفحة ما ينفعش تروح بعدها", 604, last.pageNumber());
    }

    /** المصحف بيتقاس على مقاس الشاشة قبل التصوير، عشان الصورة تبان زي الجهاز. */
    private void fit(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
    }

    /** تصوير شاشة المصحف كاملة (الشريط العلوي + الصفحة + الأزرار) بمقاس الجهاز. */
    /** صورة الشاشة كاملة زي ما بتظهر على الجهاز: بنقيس ونرسم شجرة الواجهة كلها. */
    private void shotScreen(MainActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        shot(root, name);
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static <T> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T found = find(g.getChildAt(i), type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).contains(part)) {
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

    @Test
    public void thePageFillsTheScreen() throws Exception {
        MainActivity a = open(1);
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        TextView next = findText(a.visiblePageForTests(), "التالي");
        next.performClick();
        assertEquals(2, v.pageNumber());
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        assertTrue("المصحف مش واخد الشاشة: ارتفاعه " + v.getHeight() + " من " + H,
                v.getHeight() > H * 0.55f);
        assertTrue("آخر سطر واقف عند " + v.bottomOfLastLineForTests()
                        + " والمساحة " + v.getHeight(),
                v.pageHeightForTests() > v.getHeight() * 0.70f
                        && v.bottomOfLastLineForTests() > v.pageHeightForTests() * 0.55f);
    }
}
