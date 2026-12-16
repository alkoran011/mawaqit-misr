package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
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

import java.util.ArrayList;
import java.util.List;

/**
 * حدود القراءة: اختيار جزء أو سورة يعرض حدودها بس، والتقليب يقف عند آخر صفحة فيها
 * بدل ما يكمّل في الجزء اللي بعده. وكمان الربع لازم يبان جنب الحزب فوق.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReaderScopeTest {

    private static final int W = 1080, H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private static void collectTexts(View v, List<String> out, List<TextView> views) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) { out.add(t.toString()); views.add((TextView) v); }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTexts(g.getChildAt(i), out, views);
        }
    }

    private static List<String> texts(View root) {
        List<String> out = new ArrayList<>();
        collectTexts(root, out, new ArrayList<>());
        return out;
    }

    private static boolean click(View root, String label) {
        List<String> out = new ArrayList<>();
        List<TextView> views = new ArrayList<>();
        collectTexts(root, out, views);
        for (int i = 0; i < views.size(); i++) {
            if (label.equals(out.get(i))) {
                views.get(i).performClick();
                return true;
            }
        }
        return false;
    }

    private MainActivity open(int page) {
        QuranReader.setLastPage(ctx(), page);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        a.openMushafForTests(page);
        root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return a;
    }

    private int[] juzRange(int j) {
        int first = 0, last = 0;
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            if (Mushaf.page(ctx(), p).juz == j) {
                if (first == 0) first = p;
                last = p;
            }
        }
        return new int[]{first, last};
    }

    @Test
    public void juzScopeStopsAtItsLastPage() {
        int[] r = juzRange(7);
        assertTrue("مفيش الجزء السابع", r[0] > 0 && r[1] >= r[0]);
        QuranReader.setScope(ctx(), r[0], r[1], "الجزء ٧");

        MainActivity a = open(r[1]);
        View root = a.getWindow().getDecorView();
        assertEquals("المصحف فتح على آخر صفحة في الجزء", r[1], QuranReader.lastPage(ctx()));

        assertTrue("زرار التالي مش موجود", click(root, "التالي"));
        assertEquals("التقليب عدّى آخر صفحة في الجزء", r[1], QuranReader.lastPage(ctx()));

        assertTrue("زرار السابق مش موجود", click(root, "السابق"));
        assertEquals("السابق المفروض يرجع صفحة", r[1] - 1, QuranReader.lastPage(ctx()));
    }

    @Test
    public void surahScopeStopsAtItsLastPage() {
        int first = Mushaf.pageOfSurah(ctx(), 18);
        int last = Math.max(first, Mushaf.pageOfSurah(ctx(), 19) - 1);
        QuranReader.setScope(ctx(), first, last, "سورة الكهف");

        MainActivity a = open(last);
        View root = a.getWindow().getDecorView();
        assertEquals("المصحف فتح على آخر صفحة في السورة", last, QuranReader.lastPage(ctx()));
        assertTrue("زرار التالي مش موجود", click(root, "التالي"));
        assertEquals("التقليب عدّى آخر صفحة في السورة", last, QuranReader.lastPage(ctx()));
    }

    @Test
    public void headerShowsQuarterNextToHizb() {
        QuranReader.clearScope(ctx());
        MainActivity a = open(142);
        List<String> all = texts(a.getWindow().getDecorView());
        String chip = null;
        for (String t : all) if (t.contains("الجزء") && t.contains("/")) { chip = t; break; }
        assertNotNull("مش لاقي شريحة الصفحة فوق: " + all, chip);
        assertTrue("الشريحة مش فيها الحزب: " + chip, chip.contains("• ح "));
        assertTrue("الشريحة مش فيها الربع: " + chip, chip.contains("• ر "));
    }

    @Test
    public void scopeChipShowsWhatIsSelected() {
        int[] r = juzRange(3);
        QuranReader.setScope(ctx(), r[0], r[1], "الجزء ٣");
        MainActivity a = open(r[0]);
        List<String> all = texts(a.getWindow().getDecorView());
        boolean found = false;
        for (String t : all) if (t.startsWith("محدَّد: الجزء ٣")) found = true;
        assertTrue("مفيش شريحة بتقول إيه المحدَّد: " + all, found);
    }
}
